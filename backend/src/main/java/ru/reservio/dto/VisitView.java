package ru.reservio.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import ru.reservio.entity.Visit;

public record VisitView(long id, String name, LocalDate date, Long templateId, String comment,
                        int version, List<UsageView> rows) {
    public record UsageView(long id, String amount, String norm) {}

    public static VisitView of(Visit visit) {
        var rows = visit.getUsages().stream().map(u -> new UsageView(u.getResourceId(),
            quantity(u.getActualQuantity()), quantity(u.getNormQuantity()))).toList();
        return new VisitView(visit.getId(), visit.getName(), visit.getDate(), visit.getTemplateId(),
            visit.getComment(), visit.getVersion(), rows);
    }

    private static String quantity(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
