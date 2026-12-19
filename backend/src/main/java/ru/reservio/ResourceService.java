package ru.reservio;

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
class ResourceService {
    private final ResourceRepository resources;
    private final CurrentAccount account;

    ResourceService(ResourceRepository resources, CurrentAccount account) {
        this.account = account;
        this.resources = resources;
    }

    List<Resource> list() {
        return resources.findByEnterpriseIdOrderById(account.enterpriseId());
    }

    void requireAvailable(Set<Long> ids, Set<Long> previous) {
        if (ids.isEmpty()) return;
        var rows = resources.lockRows(account.enterpriseId(), ids);
        if (rows.size() != ids.size()) throw missing();
        for (var row : rows) {
            if (row.getArchived() && !previous.contains(row.getId())) {
                throw new ResponseStatusException(CONFLICT, "Нельзя добавить ресурс из архива");
            }
        }
    }

    Resource get(long id) {
        return resources.findByEnterpriseIdAndId(account.enterpriseId(), id).orElseThrow(ResourceService::missing);
    }

    Resource lock(long id) {
        return get(resources.lockId(account.enterpriseId(), id).orElseThrow(ResourceService::missing));
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Ресурс не найден");
    }

    Resource save(Long id, ResourceInput input) {
        Resource item = id == null ? new Resource() : lock(id);
        if (id == null) item.enterpriseId = account.enterpriseId();
        if (item.used && (!item.unit.equals(input.unit().strip()) || !item.kind.equals(input.kind()))) {
            throw new ResponseStatusException(CONFLICT, "Нельзя менять вид и единицу используемого ресурса");
        }
        item.name = input.name().strip();
        item.kind = input.kind();
        item.unit = input.unit().strip();
        item.archived = input.archived();
        return resources.save(item);
    }

    void delete(long id) {
        Resource item = lock(id);
        if (item.used) {
            throw new ResponseStatusException(CONFLICT, "Ресурс использован. Перенесите его в архив");
        }
        resources.delete(item);
    }
}
