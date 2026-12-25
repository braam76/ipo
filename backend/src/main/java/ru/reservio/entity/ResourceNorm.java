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
@Table(indexes = @Index(name = "norms_by_resource", columnList = "resource_id"))
@Check(constraints = "quantity > 0")
public class ResourceNorm {
    @EmbeddedId
    private ResourceLineId id = new ResourceLineId();
    @MapsId("ownerId")
    @JoinColumn(name = "template_id", foreignKey = @ForeignKey(foreignKeyDefinition = Template.TENANT_FK))
    @OnDelete(action = OnDeleteAction.CASCADE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Template template;
    @MapsId("resourceId")
    @JoinColumn(name = "resource_id", foreignKey = @ForeignKey(foreignKeyDefinition = Resource.TENANT_FK))
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Resource resource;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private Enterprise enterprise;
    @Getter @Setter
    @Column(nullable = false, precision = 18, scale = 6)
    private BigDecimal quantity;

    public ResourceNorm(Template template, Resource resource, BigDecimal quantity) {
        this.template = template;
        this.enterprise = template.getEnterprise();
        this.resource = resource;
        this.quantity = quantity;
    }

    public long getResourceId() { return resource.getId(); }
}
