package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.entity.Assignment;
import com.ummm.dev5.routing.entity.AssignmentHistory;
import com.ummm.dev5.routing.entity.CounsellorGroup;
import com.ummm.dev5.routing.entity.CourseGroup;
import com.ummm.dev5.routing.entity.CourseItem;
import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.AssignmentType;
import com.ummm.dev5.routing.enums.GroupMemberRole;
import com.ummm.dev5.routing.repository.AssignmentHistoryRepository;
import com.ummm.dev5.routing.repository.AssignmentRepository;
import com.ummm.dev5.routing.repository.CounsellorGroupRepository;
import com.ummm.dev5.routing.repository.CourseGroupRepository;
import com.ummm.dev5.routing.repository.GroupMemberRepository;
import com.ummm.dev5.routing.service.AssignmentService;
import com.ummm.shared.events.Events;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Unit tests for automatic assignment and history. RTE-01, RTE-02, RTE-14. */
class AssignmentServiceTest {

    private final AssignmentRepository assignments = mock(AssignmentRepository.class);
    private final AssignmentHistoryRepository historyRepo = mock(AssignmentHistoryRepository.class);
    private final CounsellorGroupRepository counsellorGroups = mock(CounsellorGroupRepository.class);
    private final CourseGroupRepository courseGroups = mock(CourseGroupRepository.class);
    private final GroupMemberRepository members = mock(GroupMemberRepository.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final AssignmentService service = new AssignmentService(
            assignments, historyRepo, counsellorGroups, courseGroups, members, audit, events);

    // ---------- helpers: build the same data a real database would give ----------

    /** Course group 1 "Computing" with one course. */
    private CourseGroup computing() {
        CourseGroup cg = mock(CourseGroup.class);
        when(cg.getId()).thenReturn(1L);
        when(cg.getCourses()).thenReturn(List.of(new CourseItem("C1", "CS101", "BSc Computer Science")));
        return cg;
    }

    /** Counsellor group that links the given course groups. */
    private CounsellorGroup counsellorGroup(long id, Set<Long> courseGroupIds) {
        CounsellorGroup g = mock(CounsellorGroup.class);
        when(g.getId()).thenReturn(id);
        when(g.getCourseGroupIds()).thenReturn(courseGroupIds);
        return g;
    }

    private GroupMember member(long groupId, long staffId, int load) {
        GroupMember m = mock(GroupMember.class);
        when(m.getGroupId()).thenReturn(groupId);
        when(m.getStaffId()).thenReturn(staffId);
        when(m.getCurrentEnquiryCount()).thenReturn(load);
        return m;
    }

    /** One computing course group, one counsellor group that handles it, and these members. */
    /** One computing course group, one counsellor group that handles it, and these members. */
    private void givenComputingGroupWith(GroupMember... people) {
        // Build every mock FIRST, then do the repository stubbing (Mockito does not allow mocks inside thenReturn)
        CourseGroup computing = computing();
        CounsellorGroup group = counsellorGroup(10L, Set.of(1L));
        List<GroupMember> peopleList = List.of(people);

        when(courseGroups.findByActiveTrue()).thenReturn(List.of(computing));
        when(counsellorGroups.findByActiveTrue()).thenReturn(List.of(group));
        when(members.findByGroupIdInAndActiveTrueAndMemberRole(any(), eq(GroupMemberRole.COUNSELLOR)))
                .thenReturn(peopleList);
    }

    // ---------- tests ----------

    @Test
    void RTE01_picks_counsellor_with_fewest_enquiries() {
        givenComputingGroupWith(member(10L, 101L, 5), member(10L, 102L, 2));

        Long counsellorId = service.autoAssign("ENQ-1042", "CS101");

        assertEquals(102L, counsellorId);

        ArgumentCaptor<Assignment> saved = ArgumentCaptor.forClass(Assignment.class);
        verify(assignments).save(saved.capture());
        assertEquals("ENQ-1042", saved.getValue().getRefNo());
        assertEquals(102L, saved.getValue().getCounsellorId());
        assertEquals(10L, saved.getValue().getGroupId());
        assertEquals(AssignmentType.AUTOMATIC, saved.getValue().getAssignmentType());
        assertEquals("system", saved.getValue().getAssignedBy());

        verify(members).incrementWorkload(102L);
        verify(events).publishEvent(eq(new Events.EnquiryAssigned("ENQ-1042", 102L)));
        verify(audit).log(eq("system"), eq("ENQUIRY_AUTO_ASSIGNED"), eq("ENQUIRY"), eq("ENQ-1042"), anyString());
    }

    @Test
    void RTE02_tie_goes_to_lowest_staff_id() {
        givenComputingGroupWith(member(10L, 105L, 3), member(10L, 103L, 3));

        assertEquals(103L, service.autoAssign("ENQ-1", "CS101"));
    }

    @Test
    void RTE01_programme_can_be_code_or_name_in_any_letter_case() {
        givenComputingGroupWith(member(10L, 101L, 0));

        assertEquals(101L, service.autoAssign("ENQ-1", "cs101"));
        assertEquals(101L, service.autoAssign("ENQ-2", "bsc computer science"));
    }

    @Test
    void RTE01_course_picked_directly_on_counsellor_group_also_matches() {
        CounsellorGroup g = counsellorGroup(20L, Set.of());
        when(g.getDirectCourses()).thenReturn(List.of(new CourseItem("C9", "LAW100", "LLB Law")));
        GroupMember counsellor = member(20L, 201L, 1);   // build the mock BEFORE the repository stubbing

        when(courseGroups.findByActiveTrue()).thenReturn(List.of());
        when(counsellorGroups.findByActiveTrue()).thenReturn(List.of(g));
        when(members.findByGroupIdInAndActiveTrueAndMemberRole(any(), eq(GroupMemberRole.COUNSELLOR)))
                .thenReturn(List.of(counsellor));

        assertEquals(201L, service.autoAssign("ENQ-3", "LAW100"));
    }

    @Test
    void RTE01_second_call_returns_same_counsellor_and_creates_nothing() {
        Assignment existing = mock(Assignment.class);
        when(existing.getCounsellorId()).thenReturn(101L);
        when(assignments.findByRefNo("ENQ-1042")).thenReturn(Optional.of(existing));

        assertEquals(101L, service.autoAssign("ENQ-1042", "CS101"));

        verify(assignments, never()).save(any());
        verify(historyRepo, never()).save(any());
        verify(members, never()).incrementWorkload(any());
        verifyNoInteractions(events);
    }

    @Test
    void RTE01_no_group_for_programme_returns_null_and_audits() {
        when(courseGroups.findByActiveTrue()).thenReturn(List.of());
        when(counsellorGroups.findByActiveTrue()).thenReturn(List.of());

        assertNull(service.autoAssign("ENQ-7", "UNKNOWN"));

        verify(assignments, never()).save(any());
        verify(audit).log(eq("system"), eq("ENQUIRY_UNASSIGNED"), eq("ENQUIRY"), eq("ENQ-7"), anyString());
        verifyNoInteractions(events);
    }

    @Test
    void RTE01_group_without_counsellors_returns_null() {
        givenComputingGroupWith();   // group exists but nobody is in it

        assertNull(service.autoAssign("ENQ-8", "CS101"));
        verify(assignments, never()).save(any());
    }

    @Test
    void RTE14_first_assignment_writes_history_with_no_old_counsellor() {
        givenComputingGroupWith(member(10L, 102L, 0));

        service.autoAssign("ENQ-1042", "CS101");

        ArgumentCaptor<AssignmentHistory> saved = ArgumentCaptor.forClass(AssignmentHistory.class);
        verify(historyRepo).save(saved.capture());
        assertEquals("ENQ-1042", saved.getValue().getRefNo());
        assertNull(saved.getValue().getOldCounsellorId());
        assertEquals(102L, saved.getValue().getNewCounsellorId());
        assertEquals(AssignmentType.AUTOMATIC, saved.getValue().getChangeType());
        assertEquals("system", saved.getValue().getChangedBy());
    }

    @Test
    void RTE01_blank_reference_is_rejected() {
        assertThrows(IllegalArgumentException.class, () -> service.autoAssign(" ", "CS101"));
        assertThrows(IllegalArgumentException.class, () -> service.autoAssign("ENQ-1", null));
    }

    @Test
    void RTE01_getAssignee_returns_null_when_not_assigned() {
        assertNull(service.getAssignee("ENQ-404"));
    }
}