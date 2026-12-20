package ru.reservio.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.hibernate.jpa.HibernateHints;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import ru.reservio.dto.ReportDeviation;
import ru.reservio.dto.ReportPeriod;

@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Repository
public class ReportRepository {
    public record ResourceRow(Long id, String name, String kind, String unit, Boolean archived) {}
    public record Material(String name, String unit, Long visits, BigDecimal quantity) {}
    public record VisitInfo(String name, LocalDate date, String template, String comment) {}
    public record Line(Long visit, LocalDate date, String title, String name, String unit,
                       BigDecimal norm, BigDecimal actual, String comment) {}
    public record Totals(Long id, String name, String unit, BigDecimal norm, BigDecimal actual, BigDecimal extra) {
        ReportDeviation deviation() {
            var delta = ReportDeviation.delta(norm, actual);
            return new ReportDeviation(id, name, unit, norm, actual, extra, actual.add(extra),
                delta, ReportDeviation.percent(norm, delta));
        }
    }

    private static final String USAGE = """
        from ResourceUsage u join u.visit v join u.resource r
        where u.enterprise.id = :company
        """;
    private static final String PERIOD = USAGE + "and v.date between :start and :endDate ";
    private static final String DETAILS = """
        select v.id, v.date, v.name, r.name, r.unit, u.normQuantity, u.actualQuantity, v.comment
        """;

    private final EntityManager em;

    public void resources(long company, Consumer<ResourceRow> accept) {
        var query = em.createQuery("""
            select r.id, r.name, r.kind, r.unit, r.archived
            from Resource r where r.enterprise.id = :company order by r.id
            """, ResourceRow.class).setParameter("company", company);
        stream(query, accept);
    }

    public void materials(long company, ReportPeriod period, Consumer<Material> accept) {
        var query = em.createQuery("""
            select r.name, r.unit, count(distinct v.id), sum(u.actualQuantity)
            """ + PERIOD + """
            and r.kind = 'Материал' and u.actualQuantity > 0
            group by r.id, r.name, r.unit order by r.id
            """, Material.class);
        stream(forPeriod(query, company, period), accept);
    }

    private TypedQuery<Totals> summary(long company, ReportPeriod period) {
        var query = em.createQuery("""
            select r.id, r.name, r.unit, sum(u.normQuantity),
                   sum(case when u.normQuantity is not null then u.actualQuantity else 0 end),
                   sum(case when u.normQuantity is null then u.actualQuantity else 0 end)
            """ + PERIOD + "group by r.id, r.name, r.unit order by r.id", Totals.class);
        return forPeriod(query, company, period);
    }

    public List<ReportDeviation> preview(long company, ReportPeriod period) {
        try (var rows = summary(company, period).getResultStream()) {
            return rows.map(Totals::deviation).toList();
        }
    }

    public void deviations(long company, ReportPeriod period, Consumer<ReportDeviation> accept) {
        stream(summary(company, period), row -> accept.accept(row.deviation()));
    }

    public void details(long company, ReportPeriod period, Consumer<Line> accept) {
        var query = em.createQuery(DETAILS + PERIOD + "order by v.date, v.id, r.id", Line.class);
        stream(forPeriod(query, company, period), accept);
    }

    public VisitInfo visit(long company, long id) {
        return em.createQuery("""
            select v.name, v.date, t.name, v.comment from Visit v left join v.template t
            where v.enterprise.id = :company and v.id = :id
            """, VisitInfo.class).setParameter("company", company).setParameter("id", id)
            .getResultList().stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Визит не найден"));
    }

    public void card(long company, long id, Consumer<Line> accept) {
        var query = em.createQuery(DETAILS + USAGE + "and v.id = :id order by r.id", Line.class)
            .setParameter("company", company).setParameter("id", id);
        stream(query, accept);
    }

    private static <T> TypedQuery<T> forPeriod(TypedQuery<T> query, long company, ReportPeriod period) {
        return query.setParameter("company", company)
            .setParameter("start", period.from()).setParameter("endDate", period.to());
    }

    private static <T> void stream(TypedQuery<T> query, Consumer<T> accept) {
        try (var rows = query.setHint(HibernateHints.HINT_FETCH_SIZE, 500).getResultStream()) {
            rows.forEach(accept);
        }
    }
}
