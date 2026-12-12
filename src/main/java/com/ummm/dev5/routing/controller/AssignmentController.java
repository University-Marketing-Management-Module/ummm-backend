package com.ummm.dev5.routing.controller;

import com.ummm.dev5.routing.dto.AssignmentHistoryResponse;
import com.ummm.dev5.routing.service.AssignmentService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment endpoints.
 *   GET /api/v1/assignments/{refNo}/history   automatic + manual changes of one enquiry (needs ENQUIRY_VIEW). RTE-14.
 * Auto-assignment itself is NOT an HTTP endpoint: other modules call AssignmentApi in Java ("internal" in the contract).
 * Manual override (PUT /assignments/{refNo}) comes with T3.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/assignments")
public class AssignmentController {

    private final AssignmentService service;

    public AssignmentController(AssignmentService service) {
        this.service = service;
    }

    @GetMapping("/{refNo}/history")
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public List<AssignmentHistoryResponse> history(@PathVariable String refNo) {
        return service.history(refNo);
    }
}