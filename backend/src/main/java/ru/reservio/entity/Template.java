package ru.reservio.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Template {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    private String name;
    private boolean archived;
    private int version;
    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id.resourceId")
    private List<ResourceNorm> norms = new ArrayList<>();

    protected Template() {}

    public Template(Enterprise enterprise) {
        this.enterprise = enterprise;
    }

    public Long getId() { return id; }
    public Enterprise getEnterprise() { return enterprise; }
    public String getName() { return name; }
    public boolean isArchived() { return archived; }
    public int getVersion() { return version; }
    public List<ResourceNorm> getNorms() { return norms; }

    public void update(String name, boolean archived) {
        this.name = name;
        this.archived = archived;
        // Под блокировкой меняем версию и при правке только дочерних строк.
        if (id != null) version++;
    }
}
