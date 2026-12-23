package com.ummm.dev4.marketing.controller;

import com.ummm.dev4.marketing.dto.CampaignRequest;
import com.ummm.dev4.marketing.dto.CampaignResponse;
import com.ummm.dev4.marketing.service.CampaignService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Campaign endpoints for marketing staff (permission CAMPAIGN_MANAGE).
@RestController
@RequestMapping("/api/v1/campaigns")
@RequirePermission(Permissions.CAMPAIGN_MANAGE)
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    // Lists campaigns, newest first. Optional filter: ?active=true or ?active=false
    @GetMapping
    public List<CampaignResponse> list(
            @RequestParam(value = "active", required = false) Boolean active) {
        return campaignService.list(active);
    }

    @GetMapping("/{id}")
    public CampaignResponse get(@PathVariable Long id) {
        return campaignService.get(id);
    }

    // Creates a campaign with its tracking code.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignResponse create(@Valid @RequestBody CampaignRequest request,
                                   Authentication authentication) {
        return campaignService.create(request, actor(authentication));
    }

    // Edits a campaign (the tracking code cannot change).
    @PutMapping("/{id}")
    public CampaignResponse update(@PathVariable Long id,
                                   @Valid @RequestBody CampaignRequest request,
                                   Authentication authentication) {
        return campaignService.update(id, request, actor(authentication));
    }

    // The staff member's JWT subject, for the audit log.
    private static String actor(Authentication authentication) {
        return authentication == null ? "STAFF" : authentication.getName();
    }
}