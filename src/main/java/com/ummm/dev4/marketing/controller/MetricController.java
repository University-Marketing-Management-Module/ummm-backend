package com.ummm.dev4.marketing.controller;

import com.ummm.dev4.marketing.dto.MetricRequest;
import com.ummm.dev4.marketing.dto.MetricResponse;
import com.ummm.dev4.marketing.service.MetricService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Spend and revenue of campaigns (permission CAMPAIGN_MANAGE) and of events (permission EVENT_MANAGE).
@RestController
@RequestMapping("/api/v1")
public class MetricController {

    private final MetricService metricService;

    public MetricController(MetricService metricService) {
        this.metricService = metricService;
    }

    @GetMapping("/campaigns/{id}/metrics")
    @RequirePermission(Permissions.CAMPAIGN_MANAGE)
    public List<MetricResponse> campaignMetrics(@PathVariable Long id) {
        return metricService.campaignMetrics(id);
    }

    @PostMapping("/campaigns/{id}/metrics")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(Permissions.CAMPAIGN_MANAGE)
    public MetricResponse addCampaignMetric(@PathVariable Long id,
                                            @Valid @RequestBody MetricRequest request,
                                            Authentication authentication) {
        return metricService.addCampaignMetric(id, request, actor(authentication));
    }

    @GetMapping("/events/{id}/metrics")
    @RequirePermission(Permissions.EVENT_MANAGE)
    public List<MetricResponse> eventMetrics(@PathVariable Long id) {
        return metricService.eventMetrics(id);
    }

    @PostMapping("/events/{id}/metrics")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(Permissions.EVENT_MANAGE)
    public MetricResponse addEventMetric(@PathVariable Long id,
                                         @Valid @RequestBody MetricRequest request,
                                         Authentication authentication) {
        return metricService.addEventMetric(id, request, actor(authentication));
    }

    // The staff member's JWT subject, for the audit log.
    private static String actor(Authentication authentication) {
        return authentication == null ? "STAFF" : authentication.getName();
    }
}