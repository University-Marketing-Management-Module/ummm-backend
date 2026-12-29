package com.ummm.dev3.communication.controller;

import com.ummm.dev3.communication.dto.EngagementReport;
import com.ummm.dev3.communication.service.EngagementService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** GET /api/v1/reports/engagement (FR-COM-10, JSON only for now). */
@RestController
@RequestMapping("/api/v1/reports/engagement")
@RequirePermission(Permissions.REPORT_VIEW)
public class EngagementController {

    private final EngagementService service;

    public EngagementController(EngagementService service) {
        this.service = service;
    }

    @GetMapping
    public EngagementReport report(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "json") String format) {
        if (!"json".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("Only JSON is available; Excel and PDF export come later.");
        }
        return service.report(from, to);
    }
}
