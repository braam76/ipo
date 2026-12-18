package ru.reservio;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
class ResourceService {
    private final ResourceRepository resources;

    ResourceService(ResourceRepository resources) {
        this.resources = resources;
    }

    List<Resource> list() {
        return resources.findAll(Sort.by("id"));
    }

    Resource get(long id) {
        return resources.findById(id).orElseThrow(ResourceService::missing);
    }

    Resource lock(long id) {
        return get(resources.lockId(id).orElseThrow(ResourceService::missing));
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Ресурс не найден");
    }

    Resource save(Long id, ResourceInput input) {
        Resource item = id == null ? new Resource() : lock(id);
        if (item.used && !item.unit.equals(input.unit().strip())) {
            throw new ResponseStatusException(CONFLICT, "Единица уже использовалась и не может быть изменена");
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
