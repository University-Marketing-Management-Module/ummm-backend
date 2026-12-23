package com.ummm.dev5.routing.controller;

import com.ummm.dev5.routing.dto.AssignmentHistoryResponse;
import com.ummm.dev5.routing.dto.AssignmentResponse;
import com.ummm.dev5.routing.dto.ManualAssignRequest;
import com.ummm.dev5.routing.service.AssignmentService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment endpoints.
 *   GET /api/v1/assignments/{refNo}/history   automatic + manual changes of one enquiry (needs ENQUIRY_VIEW). RTE-14.
 *   PUT /api/v1/assignments/{refNo}           Marketing Head moves an enquiry to another person (needs ASSIGN_OVERRIDE). RTE-03.
 * Auto-assignment itself is NOT an HTTP endpoint: other modules call AssignmentApi in Java ("internal" in the contract).
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/assignments")
public class AssignmentController {

    private final AssignmentService service;

    public AssignmentController(AssignmentService service) {
        this.service = service;
    }

    /** All changes of one enquiry, oldest first. */
    @GetMapping("/{refNo}/history")
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public List<AssignmentHistoryResponse> history(@PathVariable String refNo) {
        return service.history(refNo);
    }

    /**
     * Manual override. Body: {"counsellorId": 102, "reason": "Counsellor A is on leave"}.
     * 200 with the new assignment; 400 when the reason is missing, the person is unknown or already the assignee.
     * @Valid makes Spring check the @NotNull / @NotBlank rules of ManualAssignRequest first.
     */
    @PutMapping("/{refNo}")
    @RequirePermission(Permissions.ASSIGN_OVERRIDE)
    public AssignmentResponse reassign(@PathVariable String refNo, @Valid @RequestBody ManualAssignRequest req) {
        return service.reassign(refNo, req.counsellorId(), req.reason());
    }
}