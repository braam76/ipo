package ru.reservio.entity;

import jakarta.persistence.*;

@Entity
public class Resource {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(updatable = false)
    private Enterprise enterprise;
    private String name;
    private String kind;
    private String unit;
    private boolean archived;

    protected Resource() {}

    public Resource(Enterprise enterprise) {
        this.enterprise = enterprise;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getKind() { return kind; }
    public String getUnit() { return unit; }
    public boolean isArchived() { return archived; }

    public void update(String name, String kind, String unit, boolean archived) {
        this.name = name;
        this.kind = kind;
        this.unit = unit;
        this.archived = archived;
    }
}
