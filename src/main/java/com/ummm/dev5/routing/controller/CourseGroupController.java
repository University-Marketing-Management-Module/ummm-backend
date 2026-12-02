package com.ummm.dev5.routing.controller;

import com.ummm.dev5.routing.dto.CourseGroupRequest;
import com.ummm.dev5.routing.dto.CourseGroupResponse;
import com.ummm.dev5.routing.service.CourseGroupService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Course group endpoints. All need GROUP_MANAGE. Used by the Course Groups page.
 *   GET    /api/v1/course-groups        list groups with their courses
 *   POST   /api/v1/course-groups        create (optionally with courses)
 *   PUT    /api/v1/course-groups/{id}   rename / activate / replace courses
 *   DELETE /api/v1/course-groups/{id}   delete (only when no counsellor group uses it)
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/course-groups")
@RequirePermission(Permissions.GROUP_MANAGE)
public class CourseGroupController {

    private final CourseGroupService service;

    public CourseGroupController(CourseGroupService service) {
        this.service = service;
    }

    @GetMapping
    public List<CourseGroupResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseGroupResponse create(@Valid @RequestBody CourseGroupRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public CourseGroupResponse update(@PathVariable Long id, @Valid @RequestBody CourseGroupRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}