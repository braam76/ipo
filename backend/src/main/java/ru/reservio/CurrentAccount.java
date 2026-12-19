package ru.reservio;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;
import org.springframework.web.server.ResponseStatusException;

record Enterprise(long id, String name, String address) {}
record AccountView(String login, String fullName, Enterprise enterprise) {}

@Component
@RequestScope
class CurrentAccount {
    private final HttpServletRequest request;
    private final JdbcTemplate jdbc;
    private AccountView account;

    CurrentAccount(HttpServletRequest request, JdbcTemplate jdbc) {
        this.request = request;
        this.jdbc = jdbc;
    }

    // Предприятие определяем по сессии, активность проверяем один раз на запрос.
    AccountView view() {
        if (account != null) return account;
        account = jdbc.query("""
                select a.login, a.full_name, e.id, e.name, e.address
                from account a join enterprise e on e.id = a.enterprise_id
                where a.login = ? and a.active and e.active
                """, (rs, row) -> new AccountView(rs.getString("login"), rs.getString("full_name"),
                    new Enterprise(rs.getLong("id"), rs.getString("name"), rs.getString("address"))),
                request.getRemoteUser()).stream().findFirst().orElseThrow(() -> {
                    request.getSession().invalidate();
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Войдите в систему заново");
                });
        return account;
    }

    Enterprise enterprise() { return view().enterprise(); }
    long enterpriseId() { return enterprise().id(); }
    String fullName() { return view().fullName(); }
}
