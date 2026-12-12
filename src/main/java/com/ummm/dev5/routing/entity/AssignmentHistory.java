package com.ummm.dev5.routing.entity;

import com.ummm.dev5.routing.enums.AssignmentType;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * One line in the assignment history of an enquiry. Rows are only added, never changed or deleted.
 * The first assignment has no old counsellor (oldCounsellorId is null).
 * Written by AssignmentService, read by GET /assignments/{refNo}/history. RTE-14.
 */
@Entity
@Table(name = "assignment_history")
public class AssignmentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ref_no", nullable = false)
    private String refNo;

    @Column(name = "old_counsellor_id")
    private Long oldCounsellorId;

    @Column(name = "new_counsellor_id", nullable = false)
    private Long newCounsellorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false)
    private AssignmentType changeType;

    @Column(name = "changed_by", nullable = false)
    private String changedBy;

    // Mandatory for MANUAL changes (T3), empty for automatic ones
    @Column(name = "reason")
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getRefNo() { return refNo; }
    public Long getOldCounsellorId() { return oldCounsellorId; }
    public Long getNewCounsellorId() { return newCounsellorId; }
    public AssignmentType getChangeType() { return changeType; }
    public String getChangedBy() { return changedBy; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }

    public void setRefNo(String refNo) { this.refNo = refNo; }
    public void setOldCounsellorId(Long oldCounsellorId) { this.oldCounsellorId = oldCounsellorId; }
    public void setNewCounsellorId(Long newCounsellorId) { this.newCounsellorId = newCounsellorId; }
    public void setChangeType(AssignmentType changeType) { this.changeType = changeType; }
    public void setChangedBy(String changedBy) { this.changedBy = changedBy; }
    public void setReason(String reason) { this.reason = reason; }
}