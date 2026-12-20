package ru.reservio.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(
    uniqueConstraints = @UniqueConstraint(name = "template_enterprise_id_id_key", columnNames = {"enterprise_id", "id"}),
    indexes = @Index(name = "template_name", columnList = "enterprise_id, (lower(name))", unique = true)
)
@Check(constraints = "trim(name) <> ''")
public class Template {
    static final String TENANT_FK =
        "foreign key (enterprise_id, template_id) references reservio_course.template (enterprise_id, id)";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    @Column(nullable = false, length = 100)
    private String name;
    @ColumnDefault("false")
    private boolean archived;
    @ColumnDefault("0")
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
