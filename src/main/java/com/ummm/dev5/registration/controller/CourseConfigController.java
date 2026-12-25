package com.ummm.dev5.registration.controller;

import com.ummm.dev5.registration.dto.*;
import com.ummm.dev5.registration.service.CourseConfigService;
import com.ummm.dev5.registration.service.IitApiFailedListener;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Course configuration endpoints. CFG-04. */
@RestController
@RequestMapping(ApiPaths.BASE + "/course-config")
public class CourseConfigController {

    private final IitApiFailedListener iit;
    private final CourseConfigService service;

    public CourseConfigController(IitApiFailedListener iit, CourseConfigService service) {
        this.iit = iit;
        this.service = service;
    }

    @GetMapping("/iit-status")
    @RequirePermission(Permissions.COURSE_CONFIG_VIEW)
    public IitStatusResponse iitStatus() {
        return iit.status();
    }

    @GetMapping
    @RequirePermission(Permissions.COURSE_CONFIG_VIEW)
    public List<CourseConfigResponse> list() {
        return service.list();
    }

    @PutMapping("/{courseId}")
    @RequirePermission(Permissions.COURSE_CONFIG_EDIT)
    public CourseConfigResponse save(@PathVariable String courseId,
                                     @Valid @RequestBody CourseConfigRequest req) {
        return service.save(courseId, req.overrides());
    }
}