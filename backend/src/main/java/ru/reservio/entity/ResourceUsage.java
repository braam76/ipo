package ru.reservio.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class ResourceUsage {
    @EmbeddedId
    private ResourceLineId id = new ResourceLineId();
    @MapsId("ownerId") @JoinColumn(name = "visit_id")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Visit visit;
    @MapsId("resourceId") @JoinColumn(name = "resource_id")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Resource resource;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Enterprise enterprise;
    @Column(precision = 18, scale = 6, updatable = false)
    private BigDecimal normQuantity;
    @Column(precision = 18, scale = 6)
    private BigDecimal actualQuantity;

    protected ResourceUsage() {}

    public ResourceUsage(Visit visit, Resource resource, BigDecimal norm, BigDecimal actual) {
        this.visit = visit;
        this.enterprise = visit.getEnterprise();
        this.resource = resource;
        this.normQuantity = norm;
        this.actualQuantity = actual;
    }

    public long getResourceId() { return resource.getId(); }
    public BigDecimal getNormQuantity() { return normQuantity; }
    public BigDecimal getActualQuantity() { return actualQuantity; }
    public void setActualQuantity(BigDecimal amount) { this.actualQuantity = amount; }
}
