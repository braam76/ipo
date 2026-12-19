package ru.reservio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

record SessionView(String csrf, AccountView account) {}
record EnterpriseInput(
    @NotBlank(message = "Укажите название предприятия") @Size(max = 120, message = "Название длиннее 120 символов") String name,
    @NotBlank(message = "Укажите адрес предприятия") @Size(max = 200, message = "Адрес длиннее 200 символов") String address
) {}

@RestController
@RequestMapping("/api")
class AccountController {
    private final CurrentAccount current;
    private final JdbcTemplate jdbc;

    AccountController(CurrentAccount current, JdbcTemplate jdbc) {
        this.current = current;
        this.jdbc = jdbc;
    }

    @GetMapping("/session")
    SessionView session(Principal principal, CsrfToken token) {
        return new SessionView(token.getToken(), principal == null ? null : current.view());
    }

    @PutMapping("/enterprise")
    Enterprise update(@Valid @RequestBody EnterpriseInput input) {
        return jdbc.queryForObject("""
                update enterprise set name = ?, address = ? where id = ? returning id, name, address
                """, (rs, row) -> new Enterprise(rs.getLong(1), rs.getString(2), rs.getString(3)),
                input.name().strip(), input.address().strip(), current.enterpriseId());
    }
}
