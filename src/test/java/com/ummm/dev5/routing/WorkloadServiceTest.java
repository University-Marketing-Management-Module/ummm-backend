package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ummm.dev5.routing.dto.WorkloadResponse;
import com.ummm.dev5.routing.entity.Assignment;
import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.AssignmentType;
import com.ummm.dev5.routing.enums.GroupMemberRole;
import com.ummm.dev5.routing.repository.AssignmentRepository;
import com.ummm.dev5.routing.repository.GroupMemberRepository;
import com.ummm.dev5.routing.service.WorkloadService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for the workload view. RTE-11, RTE-12. */
class WorkloadServiceTest {

    private final GroupMemberRepository members = mock(GroupMemberRepository.class);
    private final AssignmentRepository assignments = mock(AssignmentRepository.class);
    private final WorkloadService service = new WorkloadService(members, assignments);

    private GroupMember member(long groupId, long staffId, String name, int load, boolean active) {
        GroupMember m = mock(GroupMember.class);
        when(m.getGroupId()).thenReturn(groupId);
        when(m.getStaffId()).thenReturn(staffId);
        when(m.getDisplayName()).thenReturn(name);
        when(m.getMemberRole()).thenReturn(GroupMemberRole.COUNSELLOR);
        when(m.getCurrentEnquiryCount()).thenReturn(load);
        when(m.isActive()).thenReturn(active);
        return m;
    }

    private Assignment assignment(String refNo, long counsellorId, String updatedAt) {
        Assignment a = new Assignment();
        a.setRefNo(refNo);
        a.setCounsellorId(counsellorId);
        a.setAssignmentType(AssignmentType.AUTOMATIC);
        a.setAssignedBy("system");
        a.setUpdatedAt(Instant.parse(updatedAt));
        return a;
    }

    @Test
    void RTE11_least_busy_first_and_RTE12_lists_assigned_enquiries_newest_first() {
        GroupMember busy = member(10L, 101L, "Counsellor A", 2, true);
        GroupMember free = member(10L, 102L, "Counsellor B", 0, true);
        Assignment older = assignment("ENQ-1", 101L, "2026-01-01T10:00:00Z");
        Assignment newer = assignment("ENQ-2", 101L, "2026-01-02T10:00:00Z");
        when(members.findByActiveTrue()).thenReturn(List.of(busy, free));
        when(assignments.findByCounsellorIdIn(anyCollection())).thenReturn(List.of(older, newer));

        List<WorkloadResponse> result = service.workload(null, null);

        assertEquals(2, result.size());
        assertEquals(102L, result.get(0).staffId());           // least busy first
        assertEquals(0, result.get(0).assignedCount());
        assertEquals(101L, result.get(1).staffId());
        assertEquals(2, result.get(1).currentEnquiryCount());
        assertEquals(2, result.get(1).assignedCount());
        assertEquals("ENQ-2", result.get(1).enquiries().get(0).refNo());   // newest first
    }

    @Test
    void person_in_two_groups_appears_once_with_the_highest_counter() {
        GroupMember inFirst = member(10L, 101L, "Counsellor A", 3, true);
        GroupMember inSecond = member(11L, 101L, "Counsellor A", 0, true);   // counter started at 0 in the new group
        when(members.findByActiveTrue()).thenReturn(List.of(inFirst, inSecond));
        when(assignments.findByCounsellorIdIn(anyCollection())).thenReturn(List.of());

        List<WorkloadResponse> result = service.workload(null, null);

        assertEquals(1, result.size());
        assertEquals(List.of(10L, 11L), result.get(0).groupIds());
        assertEquals(3, result.get(0).currentEnquiryCount());
    }

    @Test
    void group_filter_skips_inactive_members() {
        GroupMember active = member(10L, 101L, "Counsellor A", 1, true);
        GroupMember inactive = member(10L, 102L, "Counsellor B", 0, false);
        when(members.findByGroupIdOrderByIdAsc(10L)).thenReturn(List.of(active, inactive));
        when(assignments.findByCounsellorIdIn(anyCollection())).thenReturn(List.of());

        List<WorkloadResponse> result = service.workload(10L, null);

        assertEquals(1, result.size());
        assertEquals(101L, result.get(0).staffId());
        verify(members, never()).findByActiveTrue();
    }

    @Test
    void staff_filter_returns_only_that_person() {
        GroupMember a = member(10L, 101L, "Counsellor A", 1, true);
        GroupMember b = member(10L, 102L, "Counsellor B", 0, true);
        when(members.findByActiveTrue()).thenReturn(List.of(a, b));
        when(assignments.findByCounsellorIdIn(anyCollection())).thenReturn(List.of());

        List<WorkloadResponse> result = service.workload(null, 102L);

        assertEquals(1, result.size());
        assertEquals(102L, result.get(0).staffId());
    }

    @Test
    void nobody_found_returns_empty_list_without_querying_assignments() {
        when(members.findByActiveTrue()).thenReturn(List.of());

        assertTrue(service.workload(null, null).isEmpty());
        verifyNoInteractions(assignments);
    }
}