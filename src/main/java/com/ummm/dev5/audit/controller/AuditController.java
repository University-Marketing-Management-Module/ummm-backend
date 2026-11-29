package com.ummm.dev5.audit.controller;

import com.ummm.dev5.audit.dto.AuditLogDto;
import com.ummm.dev5.audit.service.AuditService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/v1/audit-logs - searchable audit viewer.
 * Read-only: the log can be written only through AuditApi.
 * Needs the AUDIT_VIEW permission. Used by the audit viewer screen. FR-ENQ-10.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/audit-logs")  // BASE is "/api/v1"
public class AuditController {

    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    /**
     * All parameters are optional.
     * Example: /api/v1/audit-logs?actor=staff1&refNo=ENQ-1042&from=2026-11-01T00:00:00Z&page=0&size=20
     * Dates use ISO-8601 format, e.g. 2026-11-28T10:00:00Z.
     */
    @GetMapping
    @RequirePermission(Permissions.AUDIT_VIEW) // Dev1's security layer checks this permission
    public PageResponse<AuditLogDto> search(
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String refNo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(actor, action, refNo, from, to, page, size);
    }
}