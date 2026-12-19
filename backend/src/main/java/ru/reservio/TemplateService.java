package ru.reservio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

record TemplateInput(
    @NotBlank(message = "Укажите название шаблона") @Size(max = 100, message = "Название шаблона — до 100 символов") String name,
    @NotNull(message = "Укажите статус шаблона") Boolean archived,
    @PositiveOrZero(message = "Неверная версия шаблона") Integer version,
    @NotEmpty(message = "Добавьте хотя бы одну норму") List<@NotNull(message = "Пустая строка нормы") @Valid UsageInput> rows) {}

record NormView(long id, String amount) {}
record TemplateView(long id, String name, boolean archived, int version, List<NormView> rows) {}

@Service
@Transactional
class TemplateService {
    private final JdbcTemplate db;
    private final CurrentAccount account;
    private final UsageService usage;

    TemplateService(JdbcTemplate db, CurrentAccount account, UsageService usage) {
        this.db = db;
        this.account = account;
        this.usage = usage;
    }

    private List<TemplateView> find(Long id) {
        String sql = """
            select t.id, t.name, t.archived, t.version, n.resource_id, trim_scale(n.quantity)::text as amount
            from template t left join resource_norm n on n.enterprise_id = t.enterprise_id and n.template_id = t.id
            where t.enterprise_id = ?
            """ + (id == null ? "" : " and t.id = ?") + " order by t.name, t.id, n.resource_id";
        long company = account.enterpriseId();
        return db.query(sql, rs -> {
            List<TemplateView> result = new ArrayList<>();
            while (rs.next()) {
                long key = rs.getLong("id");
                if (result.isEmpty() || result.getLast().id() != key) {
                    result.add(new TemplateView(key, rs.getString("name"), rs.getBoolean("archived"),
                        rs.getInt("version"), new ArrayList<>()));
                }
                Long resource = rs.getObject("resource_id", Long.class);
                if (resource != null) {
                    result.getLast().rows().add(new NormView(resource, rs.getString("amount")));
                }
            }
            return result;
        }, id == null ? new Object[]{company} : new Object[]{company, id});
    }

    @Transactional(readOnly = true)
    List<TemplateView> list() {
        return find(null);
    }

    @Transactional(readOnly = true)
    TemplateView get(long id) {
        return find(id).stream().findFirst().orElseThrow(TemplateService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Шаблон не найден");
    }

    private int lock(long id) {
        return db.queryForList("select version from template where enterprise_id = ? and id = ? for update",
            Integer.class, account.enterpriseId(), id).stream().findFirst().orElseThrow(TemplateService::missing);
    }

    Map<Long, BigDecimal> snapshot(long id, Integer version) {
        UsageService.checkVersion(version, lock(id));
        var template = get(id);
        if (template.archived()) {
            throw new ResponseStatusException(CONFLICT, "Нельзя создать визит по архивному шаблону");
        }
        var norms = new HashMap<Long, BigDecimal>();
        for (var row : template.rows()) norms.put(row.id(), new BigDecimal(row.amount()));
        return norms;
    }

    TemplateView save(Long id, TemplateInput input) {
        long company = account.enterpriseId();
        Set<Long> previous = Set.of();
        if (id != null) {
            UsageService.checkVersion(input.version(), lock(id));
            previous = new HashSet<>(db.queryForList(
                "select resource_id from resource_norm where enterprise_id = ? and template_id = ?",
                Long.class, company, id));
        }
        var amounts = usage.amounts(input.rows(), previous, Set.of());
        if (id == null) {
            id = db.queryForObject("insert into template (enterprise_id, name, archived) values (?, ?, ?) returning id",
                Long.class, company, input.name().strip(), input.archived());
        } else {
            db.update("update template set name = ?, archived = ?, version = version + 1 where enterprise_id = ? and id = ?",
                input.name().strip(), input.archived(), company, id);
            db.update("delete from resource_norm where enterprise_id = ? and template_id = ?", company, id);
        }
        long templateId = id;
        db.batchUpdate("insert into resource_norm (enterprise_id, template_id, resource_id, quantity) values (?, ?, ?, ?)",
            amounts.entrySet(), 100, (ps, row) -> {
                ps.setLong(1, company);
                ps.setLong(2, templateId);
                ps.setLong(3, row.getKey());
                ps.setBigDecimal(4, row.getValue());
            });
        return get(id);
    }

    void delete(long id) {
        lock(id);
        long company = account.enterpriseId();
        if (db.queryForObject("select exists(select 1 from visit where enterprise_id = ? and template_id = ?)",
                Boolean.class, company, id)) {
            throw new ResponseStatusException(CONFLICT, "По шаблону созданы визиты. Перенесите его в архив");
        }
        db.update("delete from template where enterprise_id = ? and id = ?", company, id);
    }
}
