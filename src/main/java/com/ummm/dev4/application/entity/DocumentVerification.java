package com.ummm.dev4.application.entity;

import jakarta.persistence.*;
import java.time.Instant;

// One staff verification decision for a document. Rows are never changed.
@Entity
@Table(name = "document_verification")
public class DocumentVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_id", nullable = false)
    private Long documentId;

    // VERIFIED or UNCLEAR.
    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "verified_by", nullable = false)
    private String verifiedBy;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;

    // Required by JPA.
    protected DocumentVerification() {
    }

    public DocumentVerification(Long documentId, String status,
                                String remarks, String verifiedBy) {
        this.documentId = documentId;
        this.status = status;
        this.remarks = remarks;
        this.verifiedBy = verifiedBy;
        this.verifiedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getDocumentId() { return documentId; }
    public String getStatus() { return status; }
    public String getRemarks() { return remarks; }
    public String getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
}