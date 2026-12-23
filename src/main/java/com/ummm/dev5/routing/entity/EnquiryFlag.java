package com.ummm.dev5.routing.entity;

import com.ummm.dev5.routing.enums.FlagStatus;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * A shared-contact flag: two enquiries use the same contact details, so a staff member must decide
 * to keep them separate or link them. Raised by Dev2 through FlagApi, reviewed by the Marketing Head (T7). ENQ-11.
 */
@Entity
@Table(name = "enquiry_flag")
public class EnquiryFlag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ref_no", nullable = false)
    private String refNo;

    @Column(name = "other_ref_no", nullable = false)
    private String otherRefNo;

    @Column(name = "reason")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private FlagStatus status = FlagStatus.OPEN;

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getRefNo() { return refNo; }
    public String getOtherRefNo() { return otherRefNo; }
    public String getReason() { return reason; }
    public FlagStatus getStatus() { return status; }
    public String getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void setRefNo(String refNo) { this.refNo = refNo; }
    public void setOtherRefNo(String otherRefNo) { this.otherRefNo = otherRefNo; }
    public void setReason(String reason) { this.reason = reason; }
    public void setStatus(FlagStatus status) { this.status = status; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
}