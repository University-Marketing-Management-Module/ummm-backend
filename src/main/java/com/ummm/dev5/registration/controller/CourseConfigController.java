package com.ummm.dev5.registration.controller;

import com.ummm.dev5.registration.dto.IitStatusResponse;
import com.ummm.dev5.registration.service.IitApiFailedListener;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import org.springframework.web.bind.annotation.*;

/** Course configuration endpoints. CFG-04. */
@RestController
@RequestMapping(ApiPaths.BASE + "/course-config")
public class CourseConfigController {

    private final IitApiFailedListener iit;

    public CourseConfigController(IitApiFailedListener iit) {
        this.iit = iit;
    }

    /** GET /api/v1/course-config/iit-status */
    @GetMapping("/iit-status")
    @RequirePermission(Permissions.COURSE_CONFIG_VIEW)
    public IitStatusResponse iitStatus() {
        return iit.status();
    }
}