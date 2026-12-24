package com.ummm.dev4.marketing.controller;

import com.ummm.dev4.marketing.dto.SourcesResponse;
import com.ummm.dev4.marketing.service.SourceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Public endpoint (no login): /api/v1/sources is already in the PUBLIC list of SecurityConfig.
@RestController
@RequestMapping("/api/v1/sources")
public class SourceController {

    private final SourceService sourceService;

    public SourceController(SourceService sourceService) {
        this.sourceService = sourceService;
    }

    // The lists for the enquiry form. Optional ?cmp=CODE checks the campaign code of the link.
    @GetMapping
    public SourcesResponse sources(@RequestParam(value = "cmp", required = false) String cmp) {
        return sourceService.sources(cmp);
    }
}