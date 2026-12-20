package ru.reservio.dto;

import java.util.List;
import ru.reservio.entity.Template;

public record TemplateView(long id, String name, boolean archived, int version, List<NormView> rows) {
    public record NormView(long id, String amount) {}

    public static TemplateView of(Template template) {
        var rows = template.getNorms().stream().map(n -> new NormView(n.getResourceId(),
            n.getQuantity().stripTrailingZeros().toPlainString())).toList();
        return new TemplateView(template.getId(), template.getName(), template.isArchived(), template.getVersion(), rows);
    }
}
