package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.AssignmentResponse;
import com.ummm.dev5.routing.entity.Assignment;
import com.ummm.dev5.routing.entity.AssignmentHistory;
import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.AssignmentType;
import com.ummm.dev5.routing.repository.AssignmentHistoryRepository;
import com.ummm.dev5.routing.repository.AssignmentRepository;
import com.ummm.dev5.routing.repository.CounsellorGroupRepository;
import com.ummm.dev5.routing.repository.CourseGroupRepository;
import com.ummm.dev5.routing.repository.GroupMemberRepository;
import com.ummm.dev5.routing.service.AssignmentService;
import com.ummm.shared.events.Events;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Unit tests for the manual override. RTE-03, RTE-14. */
class ManualAssignmentServiceTest {

    private final AssignmentRepository assignments = mock(AssignmentRepository.class);
    private final AssignmentHistoryRepository historyRepo = mock(AssignmentHistoryRepository.class);
    private final CounsellorGroupRepository counsellorGroups = mock(CounsellorGroupRepository.class);
    private final CourseGroupRepository courseGroups = mock(CourseGroupRepository.class);
    private final GroupMemberRepository members = mock(GroupMemberRepository.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final AssignmentService service = new AssignmentService(
            assignments, historyRepo, counsellorGroups, courseGroups, members, audit, events);

    /** A group membership of one staff member. */
    private GroupMember member(long groupId, long staffId) {
        GroupMember m = mock(GroupMember.class);
        when(m.getGroupId()).thenReturn(groupId);
        when(m.getStaffId()).thenReturn(staffId);
        return m;
    }

    /** An enquiry that is already assigned automatically. */
    private Assignment assigned(String refNo, long counsellorId, long groupId) {
        Assignment a = new Assignment();
        a.setRefNo(refNo);
        a.setCounsellorId(counsellorId);
        a.setGroupId(groupId);
        a.setAssignmentType(AssignmentType.AUTOMATIC);
        a.setAssignedBy("system");
        return a;
    }

    @Test
    void RTE03_moves_enquiry_and_updates_workload_history_and_event() {
        Assignment current = assigned("ENQ-1", 101L, 10L);
        GroupMember newcomer = member(10L, 102L);
        when(assignments.findByRefNo("ENQ-1")).thenReturn(Optional.of(current));
        when(members.findByStaffIdAndActiveTrueOrderByIdAsc(102L)).thenReturn(List.of(newcomer));

        AssignmentResponse r = service.reassign("ENQ-1", 102L, "Counsellor on leave");

        assertEquals(102L, r.counsellorId());
        assertEquals(AssignmentType.MANUAL, r.assignmentType());
        verify(members).decrementWorkload(101L);   // old person has one less
        verify(members).incrementWorkload(102L);   // new person has one more

        ArgumentCaptor<AssignmentHistory> h = ArgumentCaptor.forClass(AssignmentHistory.class);
        verify(historyRepo).save(h.capture());
        assertEquals(101L, h.getValue().getOldCounsellorId());
        assertEquals(102L, h.getValue().getNewCounsellorId());
        assertEquals(AssignmentType.MANUAL, h.getValue().getChangeType());
        assertEquals("Counsellor on leave", h.getValue().getReason());

        ArgumentCaptor<Object> ev = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(ev.capture());
        assertEquals(new Events.Reassigned("ENQ-1", 101L, 102L), ev.getValue());
    }

    @Test
    void RTE03_enquiry_with_nobody_gets_first_manual_assignment() {
        GroupMember newcomer = member(10L, 102L);
        when(assignments.findByRefNo("ENQ-2")).thenReturn(Optional.empty());
        when(members.findByStaffIdAndActiveTrueOrderByIdAsc(102L)).thenReturn(List.of(newcomer));

        AssignmentResponse r = service.reassign("ENQ-2", 102L, "No group handled this programme");

        assertEquals(102L, r.counsellorId());
        verify(members, never()).decrementWorkload(org.mockito.ArgumentMatchers.anyLong());
        verify(members).incrementWorkload(102L);

        ArgumentCaptor<AssignmentHistory> h = ArgumentCaptor.forClass(AssignmentHistory.class);
        verify(historyRepo).save(h.capture());
        assertNull(h.getValue().getOldCounsellorId());

        ArgumentCaptor<Object> ev = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(ev.capture());
        assertEquals(new Events.EnquiryAssigned("ENQ-2", 102L), ev.getValue());
    }

    @Test
    void RTE03_reason_is_mandatory() {
        assertThrows(IllegalArgumentException.class, () -> service.reassign("ENQ-1", 102L, "  "));
        assertThrows(IllegalArgumentException.class, () -> service.reassign("ENQ-1", 102L, null));
        verifyNoInteractions(assignments, historyRepo, members, audit, events);
    }

    @Test
    void RTE03_person_must_be_in_a_group() {
        when(members.findByStaffIdAndActiveTrueOrderByIdAsc(999L)).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.reassign("ENQ-1", 999L, "because"));
        verify(historyRepo, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void RTE03_cannot_reassign_to_the_same_person() {
        // Build the member FIRST. Creating it inside when(...).thenReturn(...) breaks Mockito (nested stubbing).
        GroupMember sameCounsellor = member(10L, 101L);
        when(assignments.findByRefNo("ENQ-1")).thenReturn(Optional.of(assigned("ENQ-1", 101L, 10L)));
        when(members.findByStaffIdAndActiveTrueOrderByIdAsc(101L)).thenReturn(List.of(sameCounsellor));

        assertThrows(IllegalArgumentException.class, () -> service.reassign("ENQ-1", 101L, "because"));
        verify(historyRepo, never()).save(org.mockito.ArgumentMatchers.any());
    }
}