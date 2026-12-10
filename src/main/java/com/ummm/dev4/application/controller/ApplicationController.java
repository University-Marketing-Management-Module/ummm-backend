package com.ummm.dev4.application.controller;

import com.ummm.dev4.application.dto.ApplicationStartRequest;
import com.ummm.dev4.application.dto.ApplicationStartResponse;
import com.ummm.dev4.application.dto.ApplicationSubmitRequest;
import com.ummm.dev4.application.dto.ApplicationSubmitResponse;
import com.ummm.dev4.application.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

// Exposes the application REST endpoints.
@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    // Inject the application service.
    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    // Receives the application-start request.
    @PostMapping
    public ApplicationStartResponse startApplication(
            @Valid @RequestBody ApplicationStartRequest request) {

        // Delegate application-start processing to the service.
        return applicationService.startApplication(request);
    }

    // Receives the application submission (FR-APP-11, 13, 14).
    @PostMapping("/{id}/submit")
    public ApplicationSubmitResponse submitApplication(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationSubmitRequest request) {

        return applicationService.submitApplication(id, request);
    }
}