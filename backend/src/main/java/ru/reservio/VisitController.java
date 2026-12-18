package ru.reservio;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/visits")
class VisitController {
    private final UsageService service;

    VisitController(UsageService service) {
        this.service = service;
    }

    @GetMapping
    public List<VisitView> list() {
        return service.list();
    }

    @PutMapping("/{id}/usage") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void record(@PathVariable long id, @Valid @RequestBody UsageInput input) {
        service.record(id, input);
    }
}
