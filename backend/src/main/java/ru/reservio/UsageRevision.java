package ru.reservio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
class UsageRevision {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    Visit visit;
    int revision;
    String reason;

    @ElementCollection
    @CollectionTable(name = "usage_line", joinColumns = @JoinColumn(name = "revision_id"))
    List<UsageLine> lines = new ArrayList<>();
}

@Embeddable
class UsageLine {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    Resource resource;
    @Column(precision = 18, scale = 6)
    BigDecimal amount;

    protected UsageLine() {}

    UsageLine(Resource resource, BigDecimal amount) {
        this.resource = resource;
        this.amount = amount;
    }
}
