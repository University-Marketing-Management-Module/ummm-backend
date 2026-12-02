package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.CourseGroupRequest;
import com.ummm.dev5.routing.dto.CourseGroupResponse;
import com.ummm.dev5.routing.dto.CourseRef;
import com.ummm.dev5.routing.entity.CourseGroup;
import com.ummm.dev5.routing.repository.CounsellorGroupRepository;
import com.ummm.dev5.routing.repository.CourseGroupRepository;
import com.ummm.dev5.routing.service.CourseGroupService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Unit tests for course groups. */
class CourseGroupServiceTest {

    private final CourseGroupRepository groups = mock(CourseGroupRepository.class);
    private final CounsellorGroupRepository counsellorGroups = mock(CounsellorGroupRepository.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final CourseGroupService service = new CourseGroupService(groups, counsellorGroups, audit);

    // A course repeated in one request is stored only once
    @Test
    void create_drops_duplicate_courses_and_audits() {
        when(groups.save(any(CourseGroup.class))).thenAnswer(i -> i.getArgument(0));

        CourseGroupResponse res = service.create(new CourseGroupRequest("Computing", null, List.of(
                new CourseRef("C1", "CS101", "Intro"),
                new CourseRef("C1", "CS101", "Intro again"),
                new CourseRef("C2", "CS102", "Data"))));

        assertEquals(2, res.courses().size());
        assertEquals("Intro", res.courses().get(0).courseName());   // first copy wins
        verify(audit).log(anyString(), eq("COURSE_GROUP_CREATED"), eq("COURSE_GROUP"), any(), any());
    }

    @Test
    void create_rejects_duplicate_name() {
        when(groups.existsByNameIgnoreCase("Computing")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.create(new CourseGroupRequest("Computing", true, null)));
        verify(groups, never()).save(any());
    }

    // A group used by a counsellor group cannot be deleted
    @Test
    void delete_blocked_when_in_use() {
        CourseGroup g = new CourseGroup();
        g.setName("Computing");
        when(groups.findById(1L)).thenReturn(Optional.of(g));
        when(counsellorGroups.countUsingCourseGroup(1L)).thenReturn(2L);

        assertThrows(IllegalArgumentException.class, () -> service.delete(1L));
        verify(groups, never()).delete(any());
    }

    @Test
    void delete_unused_group_works_and_audits() {
        CourseGroup g = new CourseGroup();
        g.setName("Computing");
        when(groups.findById(1L)).thenReturn(Optional.of(g));
        when(counsellorGroups.countUsingCourseGroup(1L)).thenReturn(0L);

        service.delete(1L);

        verify(groups).delete(g);
        verify(audit).log(anyString(), eq("COURSE_GROUP_DELETED"), eq("COURSE_GROUP"), any(), any());
    }
}