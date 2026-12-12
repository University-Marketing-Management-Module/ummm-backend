package com.ummm.dev5.routing.entity;

import com.ummm.dev5.routing.enums.AssignmentType;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * Who an enquiry is assigned to right now. One row per enquiry (ref_no is unique).
 * counsellorId is Dev1's staff id and refNo is Dev2's enquiry reference: plain columns, no foreign keys.
 * Written by AssignmentService. RTE-01, RTE-02.
 */
@Entity
@Table(name = "assignment")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ref_no", nullable = false)
    private String refNo;

    @Column(name = "counsellor_id", nullable = false)
    private Long counsellorId;

    // Counsellor group the counsellor was picked from (same module, plain column)
    @Column(name = "group_id")
    private Long groupId;

    @Enumerated(EnumType.STRING)   // saved as the text AUTOMATIC / MANUAL
    @Column(name = "assignment_type", nullable = false)
    private AssignmentType assignmentType;

    // Staff id of the person who assigned, or "system" for automatic assignment
    @Column(name = "assigned_by", nullable = false)
    private String assignedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public String getRefNo() { return refNo; }
    public Long getCounsellorId() { return counsellorId; }
    public Long getGroupId() { return groupId; }
    public AssignmentType getAssignmentType() { return assignmentType; }
    public String getAssignedBy() { return assignedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setRefNo(String refNo) { this.refNo = refNo; }
    public void setCounsellorId(Long counsellorId) { this.counsellorId = counsellorId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }
    public void setAssignmentType(AssignmentType assignmentType) { this.assignmentType = assignmentType; }
    public void setAssignedBy(String assignedBy) { this.assignedBy = assignedBy; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}