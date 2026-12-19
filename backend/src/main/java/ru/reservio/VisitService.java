package ru.reservio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

record VisitInput(
    @NotBlank(message = "Укажите название визита") @Size(max = 150, message = "Название визита — до 150 символов") String name,
    @NotNull(message = "Укажите дату визита") @PastOrPresent(message = "Дата визита не может быть в будущем") LocalDate date,
    @Positive(message = "Неверный код шаблона") Long templateId,
    @NotNull(message = "Передайте комментарий или пустую строку") @Size(max = 500, message = "Комментарий — до 500 символов") String comment,
    @PositiveOrZero(message = "Неверная версия визита") Integer version,
    @NotNull(message = "Укажите список ресурсов") List<@NotNull(message = "Пустая строка расхода") @Valid UsageInput> rows,
    @NotNull(message = "Укажите, был ли расход") Boolean noUsage,
    @PositiveOrZero(message = "Неверная версия шаблона") Integer templateVersion) {}

record UsageView(long id, String amount, String norm) {}
record VisitView(long id, String name, LocalDate date, Long templateId, String comment, int version, List<UsageView> rows) {}

@Service
@Transactional
class VisitService {
    private final JdbcTemplate db;
    private final CurrentAccount account;
    private final TemplateService templates;
    private final UsageService usage;

    VisitService(JdbcTemplate db, CurrentAccount account, TemplateService templates, UsageService usage) {
        this.db = db;
        this.account = account;
        this.templates = templates;
        this.usage = usage;
    }

    private List<VisitView> find(Long id) {
        String sql = """
            select v.id, v.name, v.visit_date, v.template_id, v.comment, v.version,
                   u.resource_id, trim_scale(u.actual_quantity)::text as amount, trim_scale(u.norm_quantity)::text as norm
            from visit v left join resource_usage u on u.enterprise_id = v.enterprise_id and u.visit_id = v.id
            where v.enterprise_id = ?
            """ + (id == null ? "" : " and v.id = ?") + " order by v.visit_date desc, v.id desc, u.resource_id";
        long company = account.enterpriseId();
        return db.query(sql, rs -> {
            List<VisitView> result = new ArrayList<>();
            while (rs.next()) {
                long key = rs.getLong("id");
                if (result.isEmpty() || result.getLast().id() != key) {
                    result.add(new VisitView(key, rs.getString("name"), rs.getObject("visit_date", LocalDate.class),
                        rs.getObject("template_id", Long.class), rs.getString("comment"), rs.getInt("version"), new ArrayList<>()));
                }
                Long resource = rs.getObject("resource_id", Long.class);
                if (resource != null) {
                    result.getLast().rows().add(new UsageView(resource, rs.getString("amount"), rs.getString("norm")));
                }
            }
            return result;
        }, id == null ? new Object[]{company} : new Object[]{company, id});
    }

    @Transactional(readOnly = true)
    List<VisitView> list() {
        return find(null);
    }

    @Transactional(readOnly = true)
    VisitView get(long id) {
        return find(id).stream().findFirst().orElseThrow(VisitService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Визит не найден");
    }

    private VisitView lock(long id, Integer version) {
        int current = db.queryForList("select version from visit where enterprise_id = ? and id = ? for update",
            Integer.class, account.enterpriseId(), id).stream().findFirst().orElseThrow(VisitService::missing);
        UsageService.checkVersion(version, current);
        return get(id);
    }

    VisitView save(Long id, VisitInput input) {
        long company = account.enterpriseId();
        Set<Long> previous = new HashSet<>();
        Map<Long, BigDecimal> norms;
        if (id == null) {
            norms = input.templateId() == null ? Map.of() : templates.snapshot(input.templateId(), input.templateVersion());
        } else {
            // Исправления относятся к исходным нормам визита, даже если шаблон уже изменён.
            var saved = lock(id, input.version());
            if (!Objects.equals(input.templateId(), saved.templateId())) {
                throw new ResponseStatusException(BAD_REQUEST, "Нельзя изменить шаблон сохранённого визита");
            }
            norms = new HashMap<>();
            for (var row : saved.rows()) {
                previous.add(row.id());
                if (row.norm() != null) norms.put(row.id(), new BigDecimal(row.norm()));
            }
        }
        if (input.date().getYear() < 1) {
            throw new ResponseStatusException(BAD_REQUEST, "Проверьте год визита");
        }
        if (input.noUsage() && (input.templateId() != null || !input.rows().isEmpty())) {
            throw new ResponseStatusException(BAD_REQUEST, "Визит без расхода не может содержать шаблон и ресурсы");
        }
        if (!input.noUsage() && input.rows().isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "Добавьте ресурсы или отметьте визит без расхода");
        }
        var amounts = usage.amounts(input.rows(), previous, norms.keySet());
        String comment = input.comment().strip();
        if (comment.isEmpty()) {
            for (var norm : norms.entrySet()) {
                if (amounts.get(norm.getKey()).compareTo(norm.getValue()) > 0) {
                    throw new ResponseStatusException(BAD_REQUEST, "Укажите в комментарии причину превышения нормы");
                }
            }
        }
        if (id == null) {
            id = db.queryForObject("""
                insert into visit (enterprise_id, name, visit_date, template_id, comment)
                values (?, ?, ?, ?, ?) returning id
                """, Long.class, company, input.name().strip(), input.date(), input.templateId(), comment);
        } else {
            db.update("""
                update visit set name = ?, visit_date = ?, comment = ?, version = version + 1
                where enterprise_id = ? and id = ?
                """, input.name().strip(), input.date(), comment, company, id);
            db.update("delete from resource_usage where enterprise_id = ? and visit_id = ?", company, id);
        }
        if (!amounts.isEmpty()) {
            long visitId = id;
            db.batchUpdate("""
                insert into resource_usage (enterprise_id, visit_id, resource_id, norm_quantity, actual_quantity)
                values (?, ?, ?, ?, ?)
                """, amounts.entrySet(), 100, (ps, row) -> {
                    ps.setLong(1, company);
                    ps.setLong(2, visitId);
                    ps.setLong(3, row.getKey());
                    ps.setBigDecimal(4, norms.get(row.getKey()));
                    ps.setBigDecimal(5, row.getValue());
                });
        }
        return get(id);
    }

    void delete(long id) {
        if (db.update("delete from visit where enterprise_id = ? and id = ?", account.enterpriseId(), id) == 0) {
            throw missing();
        }
    }
}
