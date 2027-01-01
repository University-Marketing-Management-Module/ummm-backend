package com.ummm.dev5.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.registration.entity.ConfigSnapshot;
import com.ummm.dev5.registration.repository.ConfigSnapshotRepository;
import com.ummm.dev5.registration.service.CourseConfigService;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class CourseConfigServiceTest {

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void save_stores_and_audits_the_override() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin", null));
        var repo = mock(ConfigSnapshotRepository.class);
        var courses = mock(CourseApi.class);
        var audit = mock(AuditApi.class);
        when(courses.getCourse("C1")).thenReturn(new CourseApi.CourseDto("C1", "BSc IT"));
        var service = new CourseConfigService(repo, courses, audit, new ObjectMapper());

        var result = service.save("C1", Map.of("open", true));

        assertEquals("BSc IT", result.courseName());
        verify(repo).save(any(ConfigSnapshot.class));
        verify(audit).log("admin", "COURSE_CONFIG_UPDATED", "COURSE", "C1", "{\"open\":true}");
    }
}