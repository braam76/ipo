package ru.reservio.controller;

import ru.reservio.dto.VisitInput;
import ru.reservio.dto.VisitView;
import ru.reservio.service.VisitService;

import jakarta.validation.Valid;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@RestController
@RequestMapping("/api/visits")
class VisitController {
    private final VisitService service;

    @GetMapping
    public List<VisitView> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public VisitView get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public VisitView create(@Valid @RequestBody VisitInput input) {
        return service.save(null, input);
    }

    @PutMapping("/{id}")
    public VisitView update(@PathVariable long id, @Valid @RequestBody VisitInput input) {
        return service.save(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
