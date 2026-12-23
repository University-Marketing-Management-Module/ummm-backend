package com.ummm.dev5.routing.service;

import com.ummm.dev5.routing.dto.AssignedEnquiry;
import com.ummm.dev5.routing.dto.WorkloadResponse;
import com.ummm.dev5.routing.entity.Assignment;
import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.repository.AssignmentRepository;
import com.ummm.dev5.routing.repository.GroupMemberRepository;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds the workload view for the Marketing Head: how many enquiries each person has and which ones. RTE-11, RTE-12.
 * Read-only: it never changes counters (AssignmentService does that when it assigns or reassigns).
 * Called by WorkloadController (GET /workload).
 */
@Service
public class WorkloadService {

    private final GroupMemberRepository members;
    private final AssignmentRepository assignments;

    public WorkloadService(GroupMemberRepository members, AssignmentRepository assignments) {
        this.members = members;
        this.assignments = assignments;
    }

    /**
     * @param groupId only people of this counsellor group (null = all groups)
     * @param staffId only this one person (null = everyone)
     * @return one entry per person, least busy first (ties: lowest staff id)
     */
    @Transactional(readOnly = true)
    public List<WorkloadResponse> workload(Long groupId, Long staffId) {
        // 1. Which group memberships do we look at? Inactive members never appear.
        List<GroupMember> memberships = (groupId == null)
                ? members.findByActiveTrue()
                : members.findByGroupIdOrderByIdAsc(groupId).stream().filter(GroupMember::isActive).toList();
        if (staffId != null) {
            memberships = memberships.stream().filter(m -> staffId.equals(m.getStaffId())).toList();
        }
        if (memberships.isEmpty()) {
            return List.of();   // nothing to show: skip the assignment query completely
        }

        // 2. One person can be in several groups, so group the rows by staff id (keeps the original order)
        Map<Long, List<GroupMember>> byStaff = memberships.stream()
                .collect(Collectors.groupingBy(GroupMember::getStaffId, LinkedHashMap::new, Collectors.toList()));

        // 3. Load every enquiry held by these people with ONE query, then split per person
        Map<Long, List<Assignment>> assignedTo = assignments.findByCounsellorIdIn(byStaff.keySet()).stream()
                .collect(Collectors.groupingBy(Assignment::getCounsellorId));

        // 4. Build one answer row per person
        return byStaff.entrySet().stream()
                .map(entry -> toResponse(entry.getKey(), entry.getValue(),
                        assignedTo.getOrDefault(entry.getKey(), List.of())))
                .sorted(Comparator.comparingInt(WorkloadResponse::currentEnquiryCount)
                        .thenComparing(WorkloadResponse::staffId))
                .toList();
    }

    /** Combines one person's memberships and assignments into the response. */
    private static WorkloadResponse toResponse(Long staffId, List<GroupMember> memberships, List<Assignment> mine) {
        GroupMember first = memberships.get(0);   // name and role are taken from the first membership

        // Each membership row has its own counter. Take the highest one, so a person who was
        // added to a second group later (counter starts at 0 there) is not shown as "free".
        int counter = memberships.stream().mapToInt(GroupMember::getCurrentEnquiryCount).max().orElse(0);

        List<Long> groupIds = memberships.stream().map(GroupMember::getGroupId).distinct().toList();

        List<AssignedEnquiry> enquiries = mine.stream()
                .sorted(Comparator.comparing(Assignment::getUpdatedAt).reversed())   // newest first
                .map(a -> new AssignedEnquiry(a.getRefNo(), a.getAssignmentType(), a.getAssignedBy(), a.getUpdatedAt()))
                .toList();

        return new WorkloadResponse(staffId, first.getDisplayName(), first.getMemberRole(),
                groupIds, counter, mine.size(), enquiries);
    }
}