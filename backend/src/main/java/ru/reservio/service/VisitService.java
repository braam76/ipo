package ru.reservio.service;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.reservio.dto.VisitInput;
import ru.reservio.dto.VisitView;
import ru.reservio.entity.ResourceUsage;
import ru.reservio.entity.Visit;
import ru.reservio.repository.VisitRepository;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class VisitService {
    private final VisitRepository visits;
    private final CurrentAccount account;
    private final TemplateService templates;
    private final UsageService usage;

    VisitService(VisitRepository visits, CurrentAccount account, TemplateService templates, UsageService usage) {
        this.visits = visits;
        this.account = account;
        this.templates = templates;
        this.usage = usage;
    }

    @Transactional(readOnly = true)
    public List<VisitView> list() {
        return visits.findByEnterpriseIdOrderByDateDescIdDesc(account.enterpriseId()).stream()
            .map(VisitView::of).toList();
    }

    @Transactional(readOnly = true)
    public VisitView get(long id) {
        return visits.findByEnterpriseIdAndId(account.enterpriseId(), id)
            .map(VisitView::of).orElseThrow(VisitService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Визит не найден");
    }

    private Visit lock(long id) {
        return visits.lock(account.enterpriseId(), id).orElseThrow(VisitService::missing);
    }

    public VisitView save(Long id, VisitInput input) {
        Visit visit;
        Set<Long> previous = new HashSet<>();
        Map<Long, BigDecimal> norms = new HashMap<>();
        if (id == null) {
            var template = input.templateId() == null ? null
                : templates.snapshot(input.templateId(), input.templateVersion());
            visit = new Visit(account.enterprise(), template);
            if (template != null) {
                for (var row : template.getNorms()) norms.put(row.getResourceId(), row.getQuantity());
            }
        } else {
            visit = lock(id);
            UsageService.checkVersion(input.version(), visit.getVersion());
            if (!Objects.equals(input.templateId(), visit.getTemplateId())) {
                throw new ResponseStatusException(BAD_REQUEST, "Нельзя изменить шаблон сохранённого визита");
            }
            // Исправления относятся к снимку норм визита, а не к текущему шаблону.
            for (var row : visit.getUsages()) {
                previous.add(row.getResourceId());
                if (row.getNormQuantity() != null) norms.put(row.getResourceId(), row.getNormQuantity());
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
                if (amounts.get(norm.getKey()).quantity().compareTo(norm.getValue()) > 0) {
                    throw new ResponseStatusException(BAD_REQUEST, "Укажите в комментарии причину превышения нормы");
                }
            }
        }
        visit.update(input.name().strip(), input.date(), comment);
        var usages = visit.getUsages();
        for (var it = usages.iterator(); it.hasNext();) {
            var line = it.next();
            var next = amounts.remove(line.getResourceId());
            if (next == null) it.remove();
            else line.setActualQuantity(next.quantity());
        }
        for (var row : amounts.values()) {
            var norm = norms.get(row.resource().getId());
            usages.add(new ResourceUsage(visit, row.resource(), norm, row.quantity()));
        }
        if (id == null) visits.save(visit);
        else if (!amounts.isEmpty()) usages.sort(Comparator.comparingLong(ResourceUsage::getResourceId));
        return VisitView.of(visit);
    }

    public void delete(long id) {
        visits.delete(lock(id));
    }
}
