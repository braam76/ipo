package ru.reservio;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

record ReportPeriod(LocalDate from, LocalDate to) {
    ReportPeriod {
        if (from.isAfter(to) || from.getYear() < 1 || to.getYear() > 9999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Проверьте границы периода");
        }
    }
}

record ReportResource(long id, String name, String kind, String unit, boolean archived) {}
record ReportMaterial(String name, String unit, long visits, BigDecimal quantity) {}
record ReportVisit(String name, LocalDate date, String template, String comment) {}
record ReportLine(long visit, LocalDate date, String title, String name, String unit,
                  BigDecimal norm, BigDecimal actual, String comment) {}
record ReportDeviation(long id, String name, String unit, BigDecimal norm, BigDecimal actual,
                       BigDecimal withoutNorm, BigDecimal total, BigDecimal delta, BigDecimal percent) {
    static BigDecimal delta(BigDecimal norm, BigDecimal actual) {
        return norm == null ? null : actual.subtract(norm);
    }

    static BigDecimal percent(BigDecimal norm, BigDecimal delta) {
        return norm == null || norm.signum() == 0 ? null
            : delta.movePointRight(2).divide(norm, MathContext.DECIMAL128);
    }
}

@Repository
class ReportRepository {
    private static final String PERIOD_USAGE = """
        from visit v
        join resource_usage u on u.enterprise_id = v.enterprise_id and u.visit_id = v.id
        join resource r on r.enterprise_id = u.enterprise_id and r.id = u.resource_id
        where v.enterprise_id = ? and v.visit_date between ? and ?
        """;
    private static final String SUMMARY = """
        select r.id, r.name, r.unit, sum(u.norm_quantity) as norm,
               coalesce(sum(u.actual_quantity) filter (where u.norm_quantity is not null), 0) as actual,
               coalesce(sum(u.actual_quantity) filter (where u.norm_quantity is null), 0) as without_norm
        """ + PERIOD_USAGE + "group by r.id order by r.id";
    private static final RowMapper<ReportDeviation> DEVIATION = (rs, i) -> {
        BigDecimal norm = rs.getBigDecimal("norm");
        BigDecimal actual = rs.getBigDecimal("actual");
        BigDecimal extra = rs.getBigDecimal("without_norm");
        BigDecimal delta = ReportDeviation.delta(norm, actual);
        return new ReportDeviation(rs.getLong("id"), rs.getString("name"), rs.getString("unit"),
            norm, actual, extra, actual.add(extra), delta, ReportDeviation.percent(norm, delta));
    };

    private final JdbcTemplate jdbc;
    private final CurrentAccount account;

    ReportRepository(JdbcTemplate jdbc, CurrentAccount account) {
        this.jdbc = jdbc;
        this.account = account;
    }

    void resources(Consumer<ReportResource> accept) {
        stream("""
            select id, name, kind, unit, archived from resource where enterprise_id = ? order by id
            """, (rs, i) -> new ReportResource(rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getBoolean(5)), accept);
    }

    void materials(ReportPeriod period, Consumer<ReportMaterial> accept) {
        stream("""
            select r.name, r.unit, count(distinct v.id), sum(u.actual_quantity)
            """ + PERIOD_USAGE + """
            and r.kind = 'Материал' and u.actual_quantity > 0
            group by r.id order by r.id
            """, (rs, i) -> new ReportMaterial(rs.getString(1), rs.getString(2), rs.getLong(3),
                rs.getBigDecimal(4)), accept, period.from(), period.to());
    }

    List<ReportDeviation> preview(ReportPeriod period) {
        return jdbc.query(SUMMARY, DEVIATION, account.enterpriseId(), period.from(), period.to());
    }

    void deviations(ReportPeriod period, Consumer<ReportDeviation> accept) {
        stream(SUMMARY, DEVIATION, accept, period.from(), period.to());
    }

    void details(ReportPeriod period, Consumer<ReportLine> accept) {
        stream("""
            select v.id, v.visit_date, v.name, r.name, r.unit, u.norm_quantity, u.actual_quantity, v.comment
            """ + PERIOD_USAGE + "order by v.visit_date, v.id, r.id",
            (rs, i) -> new ReportLine(rs.getLong(1), rs.getObject(2, LocalDate.class), rs.getString(3),
                rs.getString(4), rs.getString(5), rs.getBigDecimal(6), rs.getBigDecimal(7), rs.getString(8)),
            accept, period.from(), period.to());
    }

    ReportVisit visit(long id) {
        var visits = jdbc.query("""
            select v.name, v.visit_date, t.name, v.comment from visit v
            left join template t on t.enterprise_id = v.enterprise_id and t.id = v.template_id
            where v.enterprise_id = ? and v.id = ?
            """, (rs, i) -> new ReportVisit(rs.getString(1), rs.getObject(2, LocalDate.class),
                rs.getString(3), rs.getString(4)), account.enterpriseId(), id);
        if (visits.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Визит не найден");
        return visits.getFirst();
    }

    void card(long id, ReportVisit visit, Consumer<ReportLine> accept) {
        stream("""
            select r.name, r.unit, u.norm_quantity, u.actual_quantity from resource_usage u
            join resource r on r.enterprise_id = u.enterprise_id and r.id = u.resource_id
            where u.enterprise_id = ? and u.visit_id = ? order by r.id
            """, (rs, i) -> new ReportLine(id, visit.date(), visit.name(), rs.getString(1), rs.getString(2),
                rs.getBigDecimal(3), rs.getBigDecimal(4), visit.comment()), accept, id);
    }

    private <T> void stream(String sql, RowMapper<T> mapper, Consumer<T> accept, Object... parameters) {
        jdbc.query(sql, statement -> {
            statement.setLong(1, account.enterpriseId());
            for (int i = 0; i < parameters.length; i++) statement.setObject(i + 2, parameters[i]);
            statement.setFetchSize(500);
        }, new RowCallbackHandler() {
            private int index;

            @Override
            public void processRow(java.sql.ResultSet rs) throws java.sql.SQLException {
                accept.accept(mapper.mapRow(rs, index++));
            }
        });
    }
}
