package com.ummm.dev4.marketing.controller;

import com.ummm.dev4.marketing.dto.MarketingDashboardResponse;
import com.ummm.dev4.marketing.service.MarketingDashboardService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// The marketing dashboard (permission REPORT_VIEW).
@RestController
@RequestMapping("/api/v1/dashboard")
@RequirePermission(Permissions.REPORT_VIEW)
public class MarketingDashboardController {

    private final MarketingDashboardService dashboardService;

    public MarketingDashboardController(MarketingDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // Spend, revenue, ROI and cost per lead per campaign; spend, revenue, ROI and registrations per event.
    @GetMapping("/marketing")
    public MarketingDashboardResponse marketing() {
        return dashboardService.marketing();
    }
}