package ru.reservio.controller;

import ru.reservio.dto.ResourceInput;
import ru.reservio.dto.ResourceView;
import ru.reservio.service.ResourceService;

import jakarta.validation.Valid;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import static org.springframework.http.HttpStatus.*;

@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@RestController
@RequestMapping("/api/resources")
class ResourceController {
    private final ResourceService service;

    @GetMapping
    public List<ResourceView> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public ResourceView get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping @ResponseStatus(CREATED)
    public ResourceView create(@Valid @RequestBody ResourceInput input) {
        return service.save(null, input);
    }

    @PutMapping("/{id}")
    public ResourceView update(@PathVariable long id, @Valid @RequestBody ResourceInput input) {
        return service.save(id, input);
    }

    @DeleteMapping("/{id}") @ResponseStatus(NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
