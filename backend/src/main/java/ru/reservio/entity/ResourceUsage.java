package ru.reservio.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(indexes = @Index(name = "usage_by_resource", columnList = "resource_id"))
@Check(constraints = "norm_quantity > 0 and (actual_quantity > 0 or (norm_quantity is not null and actual_quantity = 0))")
public class ResourceUsage {
    @EmbeddedId
    private ResourceLineId id = new ResourceLineId();
    @MapsId("ownerId")
    @JoinColumn(name = "visit_id", foreignKey = @ForeignKey(foreignKeyDefinition = Visit.TENANT_FK))
    @OnDelete(action = OnDeleteAction.CASCADE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Visit visit;
    @MapsId("resourceId")
    @JoinColumn(name = "resource_id", foreignKey = @ForeignKey(foreignKeyDefinition = Resource.TENANT_FK))
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Resource resource;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private Enterprise enterprise;
    @Getter
    @Column(precision = 18, scale = 6, updatable = false)
    private BigDecimal normQuantity;
    @Getter @Setter
    @Column(nullable = false, precision = 18, scale = 6)
    private BigDecimal actualQuantity;

    public ResourceUsage(Visit visit, Resource resource, BigDecimal norm, BigDecimal actual) {
        this.visit = visit;
        this.enterprise = visit.getEnterprise();
        this.resource = resource;
        this.normQuantity = norm;
        this.actualQuantity = actual;
    }

    public long getResourceId() { return resource.getId(); }
}
