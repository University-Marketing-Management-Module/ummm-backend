package com.ummm.dev5.routing.controller;

import com.ummm.dev5.routing.dto.FlagDecisionRequest;
import com.ummm.dev5.routing.dto.FlagResponse;
import com.ummm.dev5.routing.enums.FlagStatus;
import com.ummm.dev5.routing.service.FlagService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shared-contact review screen. Needs FLAG_REVIEW. ENQ-11.
 *   GET   /api/v1/flags?status=OPEN&page=0&size=20   flags, newest first (status is optional)
 *   PATCH /api/v1/flags/{id}                         keep the two enquiries separate or link them
 * Flags are RAISED by Dev2 through FlagApi (Java), so there is no HTTP endpoint for creating them.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/flags")
public class FlagController {

    private final FlagService service;

    public FlagController(FlagService service) {
        this.service = service;
    }

    /** status = OPEN, KEPT_SEPARATE or LINKED. Leave it out to list every flag. */
    @GetMapping
    @RequirePermission(Permissions.FLAG_REVIEW)
    public PageResponse<FlagResponse> list(@RequestParam(required = false) FlagStatus status,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return service.list(status, page, size);
    }

    /**
     * Body: {"decision": "LINKED" or "KEPT_SEPARATE", "note": "optional text"}.
     * 200 with the updated flag; 400 bad decision; 404 unknown flag; 409 flag already reviewed.
     */
    @PatchMapping("/{id}")
    @RequirePermission(Permissions.FLAG_REVIEW)
    public FlagResponse review(@PathVariable Long id, @Valid @RequestBody FlagDecisionRequest req) {
        return service.review(id, req.decision(), req.note());
    }
}