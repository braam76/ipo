package ru.reservio.service;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.reservio.dto.TemplateInput;
import ru.reservio.dto.TemplateView;
import ru.reservio.entity.ResourceNorm;
import ru.reservio.entity.Template;
import ru.reservio.repository.TemplateRepository;
import ru.reservio.repository.VisitRepository;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class TemplateService {
    private final TemplateRepository templates;
    private final VisitRepository visits;
    private final CurrentAccount account;
    private final UsageService usage;

    TemplateService(TemplateRepository templates, VisitRepository visits, CurrentAccount account, UsageService usage) {
        this.templates = templates;
        this.visits = visits;
        this.account = account;
        this.usage = usage;
    }

    @Transactional(readOnly = true)
    public List<TemplateView> list() {
        return templates.findByEnterpriseIdOrderByNameAscIdAsc(account.enterpriseId()).stream()
            .map(TemplateView::of).toList();
    }

    @Transactional(readOnly = true)
    public TemplateView get(long id) {
        return templates.findByEnterpriseIdAndId(account.enterpriseId(), id)
            .map(TemplateView::of).orElseThrow(TemplateService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Шаблон не найден");
    }

    private Template lock(long id) {
        return templates.lock(account.enterpriseId(), id).orElseThrow(TemplateService::missing);
    }

    Template snapshot(long id, Integer version) {
        var template = lock(id);
        UsageService.checkVersion(version, template.getVersion());
        if (template.isArchived()) {
            throw new ResponseStatusException(CONFLICT, "Нельзя создать визит по архивному шаблону");
        }
        return template;
    }

    public TemplateView save(Long id, TemplateInput input) {
        var template = id == null ? new Template(account.enterprise()) : lock(id);
        if (id != null) UsageService.checkVersion(input.version(), template.getVersion());
        var norms = template.getNorms();
        Set<Long> previous = new HashSet<>();
        for (var norm : norms) previous.add(norm.getResourceId());
        var amounts = usage.amounts(input.rows(), previous, Set.of());
        template.update(input.name().strip(), input.archived());
        for (var it = norms.iterator(); it.hasNext();) {
            var norm = it.next();
            var next = amounts.remove(norm.getResourceId());
            if (next == null) it.remove();
            else norm.setQuantity(next.quantity());
        }
        for (var row : amounts.values()) {
            norms.add(new ResourceNorm(template, row.resource(), row.quantity()));
        }
        if (id == null) templates.save(template);
        else if (!amounts.isEmpty()) norms.sort(Comparator.comparingLong(ResourceNorm::getResourceId));
        return TemplateView.of(template);
    }

    public void delete(long id) {
        var template = lock(id);
        if (visits.existsByEnterpriseIdAndTemplate_Id(account.enterpriseId(), id)) {
            throw new ResponseStatusException(CONFLICT, "По шаблону созданы визиты. Перенесите его в архив");
        }
        templates.delete(template);
    }
}
