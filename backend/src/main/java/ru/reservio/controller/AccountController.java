package ru.reservio.controller;

import jakarta.validation.Valid;
import ru.reservio.dto.AccountView;
import ru.reservio.dto.AccountView.EnterpriseView;
import ru.reservio.dto.EnterpriseInput;
import ru.reservio.service.CurrentAccount;
import java.security.Principal;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

record SessionView(String csrf, AccountView account) {}

@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@RestController
@RequestMapping("/api")
class AccountController {
    private final CurrentAccount current;

    @GetMapping("/session")
    SessionView session(Principal principal, CsrfToken token) {
        return new SessionView(token.getToken(), principal == null ? null : current.view());
    }

    @PutMapping("/enterprise")
    EnterpriseView update(@Valid @RequestBody EnterpriseInput input) {
        return current.update(input);
    }
}
