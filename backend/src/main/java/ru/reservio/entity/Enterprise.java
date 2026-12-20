package ru.reservio.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Check(constraints = "trim(name) <> '' and trim(address) <> ''")
public class Enterprise {
    @Getter
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Getter
    @Column(nullable = false, length = 120)
    private String name;
    @Getter
    @Column(nullable = false, length = 200)
    private String address;
    @ColumnDefault("true")
    private boolean active = true;
    @ColumnDefault("now()")
    @Column(nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    public Enterprise(String name, String address) {
        update(name, address);
    }

    public void update(String name, String address) {
        this.name = name;
        this.address = address;
    }
}
