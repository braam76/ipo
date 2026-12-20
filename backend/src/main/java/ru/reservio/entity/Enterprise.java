package ru.reservio.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Enterprise {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String address;
    private boolean active;
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }

    public void update(String name, String address) {
        this.name = name;
        this.address = address;
    }
}
