package ru.reservio.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class ResourceNorm {
    @EmbeddedId
    private ResourceLineId id = new ResourceLineId();
    @MapsId("ownerId") @JoinColumn(name = "template_id")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Template template;
    @MapsId("resourceId") @JoinColumn(name = "resource_id")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Resource resource;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    @Column(precision = 18, scale = 6)
    private BigDecimal quantity;

    protected ResourceNorm() {}

    public ResourceNorm(Template template, Resource resource, BigDecimal quantity) {
        this.template = template;
        this.enterprise = template.getEnterprise();
        this.resource = resource;
        this.quantity = quantity;
    }

    public long getResourceId() { return resource.getId(); }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
}
