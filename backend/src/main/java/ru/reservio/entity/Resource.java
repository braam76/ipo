package ru.reservio.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
    uniqueConstraints = @UniqueConstraint(name = "resource_enterprise_id_id_key", columnNames = {"enterprise_id", "id"}),
    indexes = @Index(name = "resource_name", columnList = "enterprise_id, (lower(name))", unique = true)
)
@Check(constraints = "trim(name) <> '' and trim(unit) <> '' and kind in ('Материал','Рабочее время','Оборудование')")
public class Resource {
    // В Java достаточно глобального id, в БД внешний ключ проверяет ещё и владельца.
    static final String TENANT_FK =
        "foreign key (enterprise_id, resource_id) references reservio_course.resource (enterprise_id, id)";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(updatable = false)
    private Enterprise enterprise;
    @Column(nullable = false, length = 70)
    private String name;
    @Column(nullable = false, length = 30)
    private String kind;
    @Column(nullable = false, length = 8)
    private String unit;
    @ColumnDefault("false")
    private boolean archived;

    public Resource(Enterprise enterprise) {
        this.enterprise = enterprise;
    }

    public void update(String name, String kind, String unit, boolean archived) {
        this.name = name;
        this.kind = kind;
        this.unit = unit;
        this.archived = archived;
    }
}
