package ru.reservio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Consumer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

record ReportResource(long id, String name, String kind, String unit) {}
record ReportLine(LocalDateTime start, long visit, String master,
                  ReportResource resource, BigDecimal amount) {}

@Repository
class ReportRepository {
    private final JdbcTemplate jdbc;

    ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String SQL = """
        select v.started_at, v.id, v.master, r.id, r.name, r.kind, r.unit, l.amount
        from visit v
        join lateral (
            select id from usage_revision where visit_id = v.id
            order by revision desc limit 1
        ) latest on true
        join usage_line l on l.revision_id = latest.id
        join resource r on r.id = l.resource_id
        where v.started_at >= ? and v.started_at < ?
        order by v.started_at, v.id, r.id
        """;

    @Transactional(readOnly = true)
    public void forPeriod(LocalDate from, LocalDate to, Consumer<ReportLine> accept) {
        jdbc.query(SQL, statement -> {
            statement.setObject(1, from.atStartOfDay());
            statement.setObject(2, to.plusDays(1).atStartOfDay());
            statement.setFetchSize(500);
        }, (RowCallbackHandler) rs -> {
            var resource = new ReportResource(rs.getLong(4), rs.getString(5),
                rs.getString(6), rs.getString(7));
            accept.accept(new ReportLine(rs.getObject(1, LocalDateTime.class),
                rs.getLong(2), rs.getString(3), resource, rs.getBigDecimal(8)));
        });
    }
}
