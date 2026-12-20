package ru.reservio.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(
    uniqueConstraints = @UniqueConstraint(name = "visit_enterprise_id_id_key", columnNames = {"enterprise_id", "id"}),
    indexes = @Index(name = "visit_by_date", columnList = "enterprise_id, visit_date, id")
)
@Check(constraints = "trim(name) <> ''")
public class Visit {
    static final String TENANT_FK =
        "foreign key (enterprise_id, visit_id) references reservio_course.visit (enterprise_id, id)";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(updatable = false, foreignKey = @ForeignKey(foreignKeyDefinition = Template.TENANT_FK))
    private Template template;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(name = "visit_date", nullable = false)
    private LocalDate date;
    @Column(nullable = false, length = 500)
    @ColumnDefault("''")
    private String comment;
    @ColumnDefault("0")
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
