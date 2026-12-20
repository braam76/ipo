package ru.reservio.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.annotation.RequestScope;
import org.springframework.web.server.ResponseStatusException;
import ru.reservio.dto.AccountView;
import ru.reservio.dto.AccountView.EnterpriseView;
import ru.reservio.dto.EnterpriseInput;
import ru.reservio.entity.Account;
import ru.reservio.entity.Enterprise;
import ru.reservio.repository.AccountRepository;

@Component
@RequestScope
public class CurrentAccount {
    private final HttpServletRequest request;
    private final AccountRepository accounts;
    private Account account;

    CurrentAccount(HttpServletRequest request, AccountRepository accounts) {
        this.request = request;
        this.accounts = accounts;
    }

    private Account current() {
        if (account == null) {
            account = accounts.findByLoginAndActiveTrueAndEnterpriseActiveTrue(request.getRemoteUser())
                .orElseThrow(() -> {
                    request.getSession().invalidate();
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Войдите в систему заново");
                });
        }
        return account;
    }

    public AccountView view() { return AccountView.of(current()); }
    public Enterprise enterprise() { return current().getEnterprise(); }
    public long enterpriseId() { return enterprise().getId(); }
    public String fullName() { return current().getFullName(); }

    @Transactional
    public EnterpriseView update(EnterpriseInput input) {
        var enterprise = enterprise();
        enterprise.update(input.name().strip(), input.address().strip());
        return EnterpriseView.of(enterprise);
    }
}
