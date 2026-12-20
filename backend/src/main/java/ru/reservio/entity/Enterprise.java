package ru.reservio.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Check(constraints = "trim(name) <> '' and trim(address) <> ''")
public class Enterprise {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 200)
    private String address;
    @ColumnDefault("true")
    private boolean active = true;
    @ColumnDefault("now()")
    @Column(nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected Enterprise() {}

    public Enterprise(String name, String address) {
        update(name, address);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }

    public void update(String name, String address) {
        this.name = name;
        this.address = address;
    }
}
