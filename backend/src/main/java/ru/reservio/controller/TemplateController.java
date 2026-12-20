package ru.reservio.controller;

import ru.reservio.dto.TemplateInput;
import ru.reservio.dto.TemplateView;
import ru.reservio.service.TemplateService;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/templates")
class TemplateController {
    private final TemplateService service;

    TemplateController(TemplateService service) {
        this.service = service;
    }

    @GetMapping
    public List<TemplateView> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public TemplateView get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public TemplateView create(@Valid @RequestBody TemplateInput input) {
        return service.save(null, input);
    }

    @PutMapping("/{id}")
    public TemplateView update(@PathVariable long id, @Valid @RequestBody TemplateInput input) {
        return service.save(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
