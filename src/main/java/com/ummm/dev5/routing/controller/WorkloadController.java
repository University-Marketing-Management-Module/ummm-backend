package com.ummm.dev5.routing.controller;

import com.ummm.dev5.routing.dto.WorkloadResponse;
import com.ummm.dev5.routing.service.WorkloadService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/v1/workload                  everyone's workload, least busy first.
 * GET /api/v1/workload?groupId=10       only one counsellor group.
 * GET /api/v1/workload?staffId=102      only one person (use it for their "my assigned enquiries" view).
 * Needs WORKLOAD_VIEW. Used by the workload screen of the Marketing Head. RTE-11, RTE-12.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/workload")
public class WorkloadController {

    private final WorkloadService service;

    public WorkloadController(WorkloadService service) {
        this.service = service;
    }

    // Both filters are optional: a missing parameter arrives here as null.
    @GetMapping
    @RequirePermission(Permissions.WORKLOAD_VIEW)
    public List<WorkloadResponse> workload(@RequestParam(required = false) Long groupId,
                                           @RequestParam(required = false) Long staffId) {
        return service.workload(groupId, staffId);
    }
}