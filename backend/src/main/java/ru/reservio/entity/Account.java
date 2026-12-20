package ru.reservio.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "account_login_key", columnNames = "login"))
@Check(constraints = "trim(login) <> '' and trim(full_name) <> ''")
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    @Column(nullable = false, length = 64)
    private String login;
    @Column(nullable = false, length = 60)
    private String passwordHash;
    @Column(nullable = false, length = 120)
    private String fullName;
    @ColumnDefault("true")
    private boolean active = true;

    protected Account() {}

    public Account(Enterprise enterprise, String login, String passwordHash, String fullName) {
        this.enterprise = enterprise;
        this.login = login;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
    }

    public String getLogin() { return login; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Enterprise getEnterprise() { return enterprise; }
}
