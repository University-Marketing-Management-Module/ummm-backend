package com.ummm.dev2.enquiry.controller;

import com.ummm.dev2.enquiry.dto.EnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.service.EnquiryService;
import com.ummm.shared.config.ApiPaths;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST controller for enquiry submission (POST /api/v1/enquiries).
 * Duplicate check, status tracking, start-application, and staff endpoints will be added in a later step.
 * Callers: Public enquiry wizard frontend (ummm-frontend/src/dev2/enquiry). FR-ENQ-01 to FR-ENQ-08.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/enquiries")
public class EnquiryController {

    private final EnquiryService enquiryService;

    /**
     * Constructs EnquiryController with EnquiryService.
     * Callers: Spring MVC and controller tests. FR-ENQ-01.
     */
    public EnquiryController(EnquiryService enquiryService) {
        this.enquiryService = enquiryService;
    }

    /**
     * Creates and persists a new public enquiry in PostgreSQL (no OTP verification yet).
     * Returns refNo, status, pendingProgrammeMatch, and deletionNotice.
     * Callers: Public enquiry wizard frontend. FR-ENQ-01, FR-ENQ-03, FR-ENQ-05 to FR-ENQ-08.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnquiryCreateResponse create(@Valid @RequestBody EnquiryCreateRequest request) {
        return enquiryService.createPublicEnquiry(request);
    }
}
