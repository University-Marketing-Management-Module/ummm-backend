package com.ummm.dev5.routing.service;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.CourseGroupRequest;
import com.ummm.dev5.routing.dto.CourseGroupResponse;
import com.ummm.dev5.routing.dto.CourseRef;
import com.ummm.dev5.routing.entity.CourseGroup;
import com.ummm.dev5.routing.repository.CounsellorGroupRepository;
import com.ummm.dev5.routing.repository.CourseGroupRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business logic for course groups. Called by CourseGroupController.
 * Rules: unique name; a course can be in many groups but only once per group;
 * a group used by a counsellor group cannot be deleted (deactivate it instead).
 */
@Service
public class CourseGroupService {

    private static final String ENTITY = AuditEntity.COURSE_GROUP;

    private final CourseGroupRepository groups;
    private final CounsellorGroupRepository counsellorGroups;
    private final AuditApi audit;

    public CourseGroupService(CourseGroupRepository groups, CounsellorGroupRepository counsellorGroups, AuditApi audit) {
        this.groups = groups;
        this.counsellorGroups = counsellorGroups;
        this.audit = audit;
    }

    /** All course groups with their courses, sorted by name. */
    @Transactional(readOnly = true)
    public List<CourseGroupResponse> list() {
        return groups.findAllByOrderByNameAsc().stream().map(CourseGroupService::toResponse).toList();
    }

    /** Creates a course group, optionally with its first courses. */
    @Transactional
    public CourseGroupResponse create(CourseGroupRequest req) {
        String name = req.name().trim();
        if (groups.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("A course group named '" + name + "' already exists");
        }
        CourseGroup g = new CourseGroup();
        g.setName(name);
        g.setActive(req.active() == null || req.active());
        replaceCourses(g, req.courses());
        CourseGroup saved = groups.save(g);

        audit.log(CurrentActor.name(), AuditAction.COURSE_GROUP_CREATED, ENTITY, String.valueOf(saved.getId()),
                "name=" + saved.getName() + ", courses=" + saved.getCourses().size());
        return toResponse(saved);
    }

    /** Renames, activates/deactivates, and/or replaces the courses of a group. */
    @Transactional
    public CourseGroupResponse update(Long id, CourseGroupRequest req) {
        CourseGroup g = find(id);
        String name = req.name().trim();
        if (groups.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException("A course group named '" + name + "' already exists");
        }
        g.setName(name);
        if (req.active() != null) {
            g.setActive(req.active());
        }
        replaceCourses(g, req.courses());   // null = leave courses unchanged
        g.setUpdatedAt(Instant.now());
        CourseGroup saved = groups.save(g);

        audit.log(CurrentActor.name(), AuditAction.COURSE_GROUP_UPDATED, ENTITY, String.valueOf(saved.getId()),
                "name=" + saved.getName() + ", active=" + saved.isActive() + ", courses=" + saved.getCourses().size());
        return toResponse(saved);
    }

    /** Deletes a group that no counsellor group uses. */
    @Transactional
    public void delete(Long id) {
        CourseGroup g = find(id);
        long used = counsellorGroups.countUsingCourseGroup(id);
        if (used > 0) {
            throw new IllegalArgumentException("Course group '" + g.getName() + "' is used by " + used
                    + " counsellor group(s). Remove it from them or deactivate it instead.");
        }
        groups.delete(g);
        audit.log(CurrentActor.name(), AuditAction.COURSE_GROUP_DELETED, ENTITY, String.valueOf(id), "name=" + g.getName());
    }

    // ---------- helpers ----------

    private CourseGroup find(Long id) {
        return groups.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course group not found: " + id));
    }

    /** Replaces the whole course list (duplicates dropped). Does nothing when refs is null. */
    private static void replaceCourses(CourseGroup g, List<CourseRef> refs) {
        if (refs == null) {
            return;
        }
        g.getCourses().clear();
        g.getCourses().addAll(CourseRef.toItems(refs));
    }

    private static CourseGroupResponse toResponse(CourseGroup g) {
        return new CourseGroupResponse(g.getId(), g.getName(), g.isActive(),
                g.getCourses().stream().map(CourseRef::from).toList());
    }
}