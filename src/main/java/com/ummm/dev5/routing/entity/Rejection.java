package com.ummm.dev5.routing.entity;

import com.ummm.dev5.routing.enums.RejectionEntityType;
import jakarta.persistence.*;
import java.time.Instant;

/** One rejection. It is never edited or deleted, so there are no setters. RTE-09, RTE-10. */
@Entity
@Table(name = "rejection")
public class Rejection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ref_no", nullable = false)
    private String refNo;

    @Enumerated(EnumType.STRING)   // saved as text, not as a number
    @Column(name = "entity_type", nullable = false)
    private RejectionEntityType entityType;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "rejected_by", nullable = false)
    private String rejectedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Rejection() {}   // JPA needs an empty constructor

    public Rejection(String refNo, RejectionEntityType entityType, String reason, String rejectedBy) {
        this.refNo = refNo;
        this.entityType = entityType;
        this.reason = reason;
        this.rejectedBy = rejectedBy;
    }

    public Long getId() { return id; }
    public String getRefNo() { return refNo; }
    public RejectionEntityType getEntityType() { return entityType; }
    public String getReason() { return reason; }
    public String getRejectedBy() { return rejectedBy; }
    public Instant getCreatedAt() { return createdAt; }
}