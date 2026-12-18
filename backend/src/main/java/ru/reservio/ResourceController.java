package ru.reservio;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/resources")
class ResourceController {
    private final ResourceService service;

    ResourceController(ResourceService service) {
        this.service = service;
    }

    @GetMapping
    public List<Resource> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public Resource get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping @ResponseStatus(CREATED)
    public Resource create(@Valid @RequestBody ResourceInput input) {
        return service.save(null, input);
    }

    @PutMapping("/{id}")
    public Resource update(@PathVariable long id, @Valid @RequestBody ResourceInput input) {
        return service.save(id, input);
    }

    @DeleteMapping("/{id}") @ResponseStatus(NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
