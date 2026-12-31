package com.ummm.dev4.application.controller;

import com.ummm.dev4.application.dto.ApplicationDetailsRequest;
import com.ummm.dev4.application.dto.ApplicationDetailsResponse;
import com.ummm.dev4.application.dto.ApplicationStartRequest;
import com.ummm.dev4.application.dto.ApplicationStartResponse;
import com.ummm.dev4.application.dto.ApplicationSubmitRequest;
import com.ummm.dev4.application.dto.ApplicationSubmitResponse;
import com.ummm.dev4.application.service.ApplicationDetailsService;
import com.ummm.dev4.application.service.ApplicationService;
import com.ummm.shared.permissions.Permissions;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.ummm.dev4.application.dto.ApplicationListItem;
import com.ummm.dev4.application.service.ApplicationListService;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;

// Exposes the application REST endpoints.
@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final ApplicationDetailsService detailsService;
    private final ApplicationListService listService;

    public ApplicationController(ApplicationService applicationService,
                                 ApplicationDetailsService detailsService,
                                 ApplicationListService listService) {
        this.applicationService = applicationService;
        this.detailsService = detailsService;
        this.listService = listService;
    }

    // Staff list of applications, newest first. Filters (all optional): status, documentCompletion, refNo.
    @GetMapping
    @RequirePermission(Permissions.APPLICATION_REVIEW)
    public PageResponse<ApplicationListItem> list(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "documentCompletion", required = false) String documentCompletion,
            @RequestParam(value = "refNo", required = false) String refNo,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return listService.list(status, documentCompletion, refNo, page, size);
    }

    // Receives the application-start request.
    @PostMapping
    public ApplicationStartResponse startApplication(
            @Valid @RequestBody ApplicationStartRequest request) {
        return applicationService.startApplication(request);
    }

    // Receives the application submission (FR-APP-11, 13, 14).
    @PostMapping("/{id}/submit")
    public ApplicationSubmitResponse submitApplication(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationSubmitRequest request) {
        return applicationService.submitApplication(id, request);
    }

    // Reads an application. Applicants send their token in a header.
    @GetMapping("/{id}")
    public ApplicationDetailsResponse getApplication(
            @PathVariable Long id,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken,
            Authentication authentication) {
        return detailsService.getDetails(id, linkToken, otpToken, isReviewer(authentication));
    }



    // Edits the personal and course details (FR-APP-05, FR-APP-12).
    @PutMapping("/{id}")
    public ApplicationDetailsResponse updateApplication(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationDetailsRequest request,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken,
            Authentication authentication) {
        return detailsService.updateDetails(
                id, request, linkToken, otpToken, isReviewer(authentication));
    }

    // Staff with the APPLICATION_REVIEW permission (DEV01 puts it in the JWT as PERM_...).
    private static boolean isReviewer(Authentication authentication) {
        String required = "PERM_" + Permissions.APPLICATION_REVIEW;
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> required.equals(authority.getAuthority()));
    }
}