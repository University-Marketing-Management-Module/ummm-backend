package com.ummm.dev5.routing.entity;

import com.ummm.dev5.routing.enums.GroupMemberRole;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * One counsellor or marketing officer inside a group.
 * staffId is Dev1's staff user id, stored as a plain number (no foreign key across modules).
 * Used by GroupService (T1), and later by auto-assignment and workload (T2, T4). RTE-13.
 */
@Entity
@Table(name = "group_member")
public class GroupMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Plain id of the group (same module, so a simple column is enough)
    @Column(name = "group_id", nullable = false)
    private Long groupId;

    @Column(name = "staff_id", nullable = false)
    private Long staffId;

    @Column(name = "display_name")
    private String displayName;

    @Enumerated(EnumType.STRING)   // saved as the text COUNSELLOR / MARKETING_OFFICER
    @Column(name = "member_role", nullable = false)
    private GroupMemberRole memberRole;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    // How many enquiries this person currently has. Changed by T2/T3/T4.
    @Column(name = "current_enquiry_count", nullable = false)
    private int currentEnquiryCount = 0;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public Long getStaffId() { return staffId; }
    public String getDisplayName() { return displayName; }
    public GroupMemberRole getMemberRole() { return memberRole; }
    public boolean isActive() { return active; }
    public int getCurrentEnquiryCount() { return currentEnquiryCount; }
    public Instant getCreatedAt() { return createdAt; }

    public void setGroupId(Long groupId) { this.groupId = groupId; }
    public void setStaffId(Long staffId) { this.staffId = staffId; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setMemberRole(GroupMemberRole memberRole) { this.memberRole = memberRole; }
    public void setActive(boolean active) { this.active = active; }
    public void setCurrentEnquiryCount(int currentEnquiryCount) { this.currentEnquiryCount = currentEnquiryCount; }
}