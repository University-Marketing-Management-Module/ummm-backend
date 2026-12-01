package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.GroupRequest;
import com.ummm.dev5.routing.dto.GroupResponse;
import com.ummm.dev5.routing.dto.MemberRequest;
import com.ummm.dev5.routing.entity.CounsellorGroup;
import com.ummm.dev5.routing.entity.CourseGroup;
import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.GroupMemberRole;
import com.ummm.dev5.routing.repository.CounsellorGroupRepository;
import com.ummm.dev5.routing.repository.CourseGroupRepository;
import com.ummm.dev5.routing.repository.GroupMemberRepository;
import com.ummm.dev5.routing.service.GroupService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

/** Unit tests for counsellor groups. RTE-13. */
class GroupServiceTest {

    private final CounsellorGroupRepository groups = mock(CounsellorGroupRepository.class);
    private final GroupMemberRepository members = mock(GroupMemberRepository.class);
    private final CourseGroupRepository courseGroups = mock(CourseGroupRepository.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final GroupService service = new GroupService(groups, members, courseGroups, audit);

    private CourseGroup courseGroup(long id, String name) {
        CourseGroup cg = mock(CourseGroup.class);
        when(cg.getId()).thenReturn(id);
        when(cg.getName()).thenReturn(name);
        return cg;
    }

    // Create with a course group and two staff in one call
    @Test
    void create_with_course_groups_and_members() {

        // Create the mock BEFORE starting the repository stubbing
        CourseGroup cg = courseGroup(1L, "Computing");

        when(courseGroups.findAllById(any()))
                .thenReturn(List.of(cg));

        when(groups.save(any(CounsellorGroup.class)))
                .thenAnswer(i -> i.getArgument(0));

        GroupResponse res = service.create(
                new GroupRequest(
                        "Computing Counsellors",
                        null,
                        List.of(1L),
                        null,
                        List.of(
                                new MemberRequest(101L, "Nimal", null),
                                new MemberRequest(102L, "Kamal", GroupMemberRole.COUNSELLOR)
                        )
                )
        );

        assertEquals("Computing", res.courseGroups().get(0).name());
        assertEquals(true, res.active());

        verify(members, times(2)).save(any(GroupMember.class));

        verify(audit).log(
                anyString(),
                eq("GROUP_CREATED"),
                eq("COUNSELLOR_GROUP"),
                any(),
                any()
        );
    }
    // A course group id that does not exist is rejected
    @Test
    void create_rejects_unknown_course_group() {
        when(courseGroups.findAllById(any())).thenReturn(List.of());   // nothing found
        assertThrows(IllegalArgumentException.class,
                () -> service.create(new GroupRequest("X", true, List.of(99L), null, null)));
        verify(groups, never()).save(any());
    }

    @Test
    void create_rejects_duplicate_name() {
        when(groups.existsByNameIgnoreCase("X")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.create(new GroupRequest("X", true, null, null, null)));
    }

    // Role defaults to COUNSELLOR
    @Test
    void addMember_defaults_role_to_counsellor() {
        when(groups.findById(1L)).thenReturn(Optional.of(new CounsellorGroup()));
        service.addMember(1L, new MemberRequest(101L, "Nimal", null));

        ArgumentCaptor<GroupMember> cap = ArgumentCaptor.forClass(GroupMember.class);
        verify(members).save(cap.capture());
        assertEquals(GroupMemberRole.COUNSELLOR, cap.getValue().getMemberRole());
    }

    // The same person may be in several groups (only a repeat in the SAME group is rejected)
    @Test
    void same_staff_can_join_a_second_group() {
        when(groups.findById(2L)).thenReturn(Optional.of(new CounsellorGroup()));
        when(members.existsByGroupIdAndStaffId(1L, 101L)).thenReturn(true);    // already in group 1
        when(members.existsByGroupIdAndStaffId(2L, 101L)).thenReturn(false);   // not in group 2

        service.addMember(2L, new MemberRequest(101L, "Nimal", null));

        verify(members).save(any(GroupMember.class));
    }

    @Test
    void addMember_rejects_repeat_in_same_group() {
        when(groups.findById(1L)).thenReturn(Optional.of(new CounsellorGroup()));
        when(members.existsByGroupIdAndStaffId(1L, 101L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.addMember(1L, new MemberRequest(101L, "Nimal", null)));
        verify(members, never()).save(any());
    }

    @Test
    void update_unknown_group_is_404() {
        when(groups.findById(anyLong())).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class,
                () -> service.update(99L, new GroupRequest("X", true, null, null, null)));
    }
}