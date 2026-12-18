package ru.reservio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

record LineInput(@NotNull Long id, @NotNull @Positive @Digits(integer=12, fraction=6) BigDecimal amount) {}
record UsageInput(@NotNull @PositiveOrZero Integer revision, @NotNull @Size(max=500) String reason,
                  @NotNull List<@NotNull @Valid LineInput> rows) {}
record RowView(Long id, String amount) {}
record VisitView(Long id, String date, String time, String client, String service,
                 String master, int revision, List<RowView> rows) {}

@Service
class UsageService {
    private final VisitRepository visits;
    private final RevisionRepository revisions;
    private final ResourceService resources;

    UsageService(VisitRepository visits, RevisionRepository revisions, ResourceService resources) {
        this.visits = visits;
        this.revisions = revisions;
        this.resources = resources;
    }

    @Transactional(readOnly = true)
    List<VisitView> list() {
        Map<Long, UsageRevision> latest = new HashMap<>();
        for (var r : revisions.latest()) latest.put(r.visit.id, r);
        return visits.findAll(Sort.by("startedAt")).stream().map(v -> {
            var current = latest.get(v.id);
            var rows = current == null ? null : current.lines.stream().map(l ->
                new RowView(l.resource.id, l.amount.stripTrailingZeros().toPlainString().replace('.', ','))
            ).toList();
            return new VisitView(v.id, v.startedAt.toLocalDate().toString(), v.startedAt.toLocalTime().toString(),
                v.client, v.service, v.master, current == null ? 0 : current.revision, rows);
        }).toList();
    }

    @Transactional
    void record(long id, UsageInput input) {
        Visit visit = visits.findForUpdateById(id).orElseThrow(() ->
            new ResponseStatusException(NOT_FOUND, "Визит не найден"));
        var previous = revisions.findFirstByVisitOrderByRevisionDesc(visit).orElse(null);
        if (input.revision() != (previous == null ? 0 : previous.revision)) {
            throw new ResponseStatusException(CONFLICT, "Расход уже изменён. Обновите журнал");
        }
        if (previous != null && input.reason().isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "Нужна причина исправления");
        }
        var next = new UsageRevision();
        next.visit = visit;
        next.revision = input.revision() + 1;
        next.reason = input.reason().strip();
        // Блокируем ресурсы в одинаковом порядке для всех визитов.
        var amounts = new TreeMap<Long, BigDecimal>();
        for (var line : input.rows()) {
            if (amounts.put(line.id(), line.amount()) != null) {
                throw new ResponseStatusException(BAD_REQUEST, "Ресурс повторяется");
            }
        }
        amounts.forEach((key, amount) -> {
            Resource resource = resources.lock(key);
            if (resource.archived && (previous == null || previous.lines.stream()
                    .noneMatch(l -> l.resource.equals(resource)))) {
                throw new ResponseStatusException(CONFLICT, "Ресурс в архиве");
            }
            next.lines.add(new UsageLine(resource, amount));
        });
        revisions.save(next);
    }
}
