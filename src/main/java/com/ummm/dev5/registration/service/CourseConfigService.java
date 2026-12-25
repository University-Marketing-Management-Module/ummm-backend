package com.ummm.dev5.registration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.registration.dto.CourseConfigResponse;
import com.ummm.dev5.registration.entity.ConfigSnapshot;
import com.ummm.dev5.registration.repository.ConfigSnapshotRepository;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin overrides on top of the live IIT course data. */
@Service
public class CourseConfigService {
    private final ConfigSnapshotRepository repo;
    private final CourseApi courses;
    private final AuditApi audit;
    private final ObjectMapper json;

    public CourseConfigService(ConfigSnapshotRepository repo, CourseApi courses,
                               AuditApi audit, ObjectMapper json) {
        this.repo = repo;
        this.courses = courses;
        this.audit = audit;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<CourseConfigResponse> list() {
        return repo.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CourseConfigResponse save(String courseId, Map<String, Object> overrides) {
        String name = courses.getCourse(courseId).name(); // also checks the course exists
        ConfigSnapshot row = repo.findByCourseId(courseId).orElseGet(() -> new ConfigSnapshot(courseId));
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        String text = json.valueToTree(overrides).toString();
        row.change(name, text, actor);
        repo.save(row);
        audit.log(actor, "COURSE_CONFIG_UPDATED", "COURSE", courseId, text);
        return toResponse(row);
    }

    private CourseConfigResponse toResponse(ConfigSnapshot row) {
        try {
            return new CourseConfigResponse(row.getCourseId(), row.getCourseName(),
                    json.readTree(row.getOverrides()), row.getUpdatedAt());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored course config is not valid JSON", e);
        }
    }
}