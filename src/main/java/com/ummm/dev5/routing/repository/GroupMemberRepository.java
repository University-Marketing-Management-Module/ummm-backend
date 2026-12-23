package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.GroupMemberRole;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database access for group_member. Used by GroupService, AssignmentService and WorkloadService. */
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    /** Members of one group, in the order they were added. */
    List<GroupMember> findByGroupIdOrderByIdAsc(Long groupId);

    /** Members of many groups at once (avoids one query per group on the list screen). */
    List<GroupMember> findByGroupIdIn(Collection<Long> groupIds);

    /** Is this person already in this group? */
    boolean existsByGroupIdAndStaffId(Long groupId, Long staffId);

    /** Active people of the given role in the given groups. Used by AssignmentService (T2) to find who can get an enquiry. */
    List<GroupMember> findByGroupIdInAndActiveTrueAndMemberRole(Collection<Long> groupIds, GroupMemberRole memberRole);

    /** (T4) every ACTIVE member of every group. Used by the workload view (GET /workload). */
    List<GroupMember> findByActiveTrue();

    /**
     * NEW (T3): every ACTIVE group membership of one staff member, oldest first.
     * Used by manual override to check that the chosen person really is a member of some group.
     */
    List<GroupMember> findByStaffIdAndActiveTrueOrderByIdAsc(Long staffId);

    /**
     * Adds 1 to the workload counter of a person in EVERY group they belong to (one SQL statement,
     * so two assignments at the same time cannot overwrite each other). Used by AssignmentService (T2, T3).
     */
    @Modifying
    @Query("update GroupMember m set m.currentEnquiryCount = m.currentEnquiryCount + 1 where m.staffId = :staffId")
    int incrementWorkload(@Param("staffId") Long staffId);

    /**
     * NEW (T3): takes 1 off the workload counter of a person in EVERY group they belong to.
     * The "> 0" condition makes sure the counter can never go below zero.
     * Used when an enquiry is moved away from that person.
     */
    @Modifying
    @Query("update GroupMember m set m.currentEnquiryCount = m.currentEnquiryCount - 1 "
            + "where m.staffId = :staffId and m.currentEnquiryCount > 0")
    int decrementWorkload(@Param("staffId") Long staffId);
}