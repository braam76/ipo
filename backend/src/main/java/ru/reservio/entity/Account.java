package ru.reservio.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "account_login_key", columnNames = "login"))
@Check(constraints = "trim(login) <> '' and trim(full_name) <> ''")
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Getter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    @Getter
    @Column(nullable = false, length = 64)
    private String login;
    @Getter
    @Column(nullable = false, length = 60)
    private String passwordHash;
    @Getter
    @Column(nullable = false, length = 120)
    private String fullName;
    @ColumnDefault("true")
    private boolean active = true;

    public Account(Enterprise enterprise, String login, String passwordHash, String fullName) {
        this.enterprise = enterprise;
        this.login = login;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
    }
}
