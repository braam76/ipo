package ru.reservio.service;

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.reservio.dto.ResourceInput;
import ru.reservio.dto.ResourceView;
import ru.reservio.entity.Resource;
import ru.reservio.repository.ResourceRepository;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class ResourceService {
    private final ResourceRepository resources;
    private final CurrentAccount account;

    ResourceService(ResourceRepository resources, CurrentAccount account) {
        this.account = account;
        this.resources = resources;
    }

    @Transactional(readOnly = true)
    public List<ResourceView> list() {
        return resources.views(account.enterpriseId(), null);
    }

    @Transactional(readOnly = true)
    public ResourceView get(long id) {
        return resources.views(account.enterpriseId(), id).stream().findFirst().orElseThrow(ResourceService::missing);
    }

    List<Resource> requireAvailable(Set<Long> ids, Set<Long> previous) {
        if (ids.isEmpty()) return List.of();
        var rows = resources.lockRows(account.enterpriseId(), ids);
        if (rows.size() != ids.size()) throw missing();
        for (Resource row : rows) {
            if (row.isArchived() && !previous.contains(row.getId())) {
                throw new ResponseStatusException(CONFLICT, "Нельзя добавить ресурс из архива");
            }
        }
        return rows;
    }

    private Resource lock(long id) {
        return resources.lockRows(account.enterpriseId(), Set.of(id)).stream().findFirst()
            .orElseThrow(ResourceService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Ресурс не найден");
    }

    public ResourceView save(Long id, ResourceInput input) {
        var item = id == null ? new Resource(account.enterprise()) : lock(id);
        boolean used = id != null && get(id).used();
        String unit = input.unit().strip();
        if (used && (!item.getUnit().equals(unit) || !item.getKind().equals(input.kind()))) {
            throw new ResponseStatusException(CONFLICT, "Нельзя менять вид и единицу используемого ресурса");
        }
        item.update(input.name().strip(), input.kind(), unit, input.archived());
        if (id == null) resources.save(item);
        return new ResourceView(item, used);
    }

    public void delete(long id) {
        var item = lock(id);
        if (get(id).used()) {
            throw new ResponseStatusException(CONFLICT, "Ресурс использован. Перенесите его в архив");
        }
        resources.delete(item);
    }
}
