package ru.reservio.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Visit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(updatable = false)
    private Template template;
    private String name;
    @Column(name = "visit_date")
    private LocalDate date;
    private String comment;
    private int version;
    @OneToMany(mappedBy = "visit", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id.resourceId")
    private List<ResourceUsage> usages = new ArrayList<>();

    protected Visit() {}

    public Visit(Enterprise enterprise, Template template) {
        this.enterprise = enterprise;
        this.template = template;
    }

    public Long getId() { return id; }
    public Enterprise getEnterprise() { return enterprise; }
    public Long getTemplateId() { return template == null ? null : template.getId(); }
    public String getName() { return name; }
    public LocalDate getDate() { return date; }
    public String getComment() { return comment; }
    public int getVersion() { return version; }
    public List<ResourceUsage> getUsages() { return usages; }

    public void update(String name, LocalDate date, String comment) {
        this.name = name;
        this.date = date;
        this.comment = comment;
        if (id != null) version++;
    }
}
