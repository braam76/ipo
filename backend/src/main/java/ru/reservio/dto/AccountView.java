package ru.reservio.dto;

import ru.reservio.entity.Account;
import ru.reservio.entity.Enterprise;

public record AccountView(String login, String fullName, EnterpriseView enterprise) {
    public record EnterpriseView(long id, String name, String address) {
        public static EnterpriseView of(Enterprise enterprise) {
            return new EnterpriseView(enterprise.getId(), enterprise.getName(), enterprise.getAddress());
        }
    }

    public static AccountView of(Account account) {
        return new AccountView(account.getLogin(), account.getFullName(), EnterpriseView.of(account.getEnterprise()));
    }
}
