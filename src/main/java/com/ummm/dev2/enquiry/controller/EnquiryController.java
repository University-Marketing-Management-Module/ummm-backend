package com.ummm.dev2.enquiry.controller;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev2.enquiry.api.EnquiryApi.ContactDto;
import com.ummm.dev2.enquiry.api.EnquiryApi.EnquiryDto;
import com.ummm.dev2.enquiry.dto.DuplicateCheckRequest;
import com.ummm.dev2.enquiry.dto.DuplicateCheckResponse;
import com.ummm.dev2.enquiry.dto.EnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.dto.EnquiryStatusRequest;
import com.ummm.dev2.enquiry.dto.EnquiryStatusResponse;
import com.ummm.dev2.enquiry.dto.StaffEnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.UpdateEnquiryStatusRequest;
import com.ummm.dev2.enquiry.dto.UpdateProgrammeMatchRequest;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.service.DuplicateCheckService;
import com.ummm.dev2.enquiry.service.EnquiryService;
import com.ummm.dev2.enquiry.service.EnquiryStatusService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for all public, staff, and enquiry management endpoints under /api/v1/enquiries.
 * Purpose: handles duplicate checking, public submission (with OTP), status tracking, staff intake, search, statistics, status updates, and programme matching.
 * Callers: Public portal/wizard frontend and authenticated staff console. FR-ENQ-01 to FR-ENQ-09, FR-RTE-09.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/enquiries")
public class EnquiryController {

    private final EnquiryService enquiryService;
    private final DuplicateCheckService duplicateCheckService;
    private final EnquiryStatusService statusService;
    private final EnquiryApi enquiryApi;

    /**
     * Constructs EnquiryController with enquiry services and EnquiryApi.
     * Callers: Spring MVC and controller tests. FR-ENQ-01 to FR-ENQ-09.
     */
    public EnquiryController(
            EnquiryService enquiryService,
            DuplicateCheckService duplicateCheckService,
            EnquiryStatusService statusService,
            EnquiryApi enquiryApi) {
        this.enquiryService = enquiryService;
        this.duplicateCheckService = duplicateCheckService;
        this.statusService = statusService;
        this.enquiryApi = enquiryApi;
    }

    /**
     * Checks for exact duplicate or shared-contact enquiries by email and phone.
     * Callers: Public enquiry wizard frontend. FR-ENQ-02.
     */
    @PostMapping("/duplicate-check")
    public DuplicateCheckResponse duplicateCheck(
            @Valid @RequestBody DuplicateCheckRequest request,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken) {
        return duplicateCheckService.check(request, otpToken);
    }

    /**
     * Creates and persists a public enquiry after consent, dual-channel OTP, guardian, and programme checks.
     * Callers: Public enquiry wizard frontend. FR-ENQ-01 to FR-ENQ-08.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnquiryCreateResponse create(@Valid @RequestBody EnquiryCreateRequest request) {
        return enquiryService.createPublicEnquiry(request);
    }

    /**
     * Tracks enquiry status using reference number and ENQUIRY_STATUS OTP token (no login required).
     * Callers: Public status tracking page. FR-ENQ-09.
     */
    @PostMapping("/status")
    public EnquiryStatusResponse status(@Valid @RequestBody EnquiryStatusRequest request) {
        return statusService.trackStatus(request);
    }

    /**
     * Records a staff-entered enquiry (walk-in, telephone, or event).
     * Callers: Staff intake screen. FR-ENQ-06, FR-RTE-09.
     */
    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(Permissions.ENQUIRY_CREATE_STAFF)
    public EnquiryCreateResponse createByStaff(
            @Valid @RequestBody StaffEnquiryCreateRequest request,
            Authentication auth) {
        String actor = auth != null ? auth.getName() : "STAFF";
        return enquiryService.createStaffEnquiry(request, actor);
    }

    /**
     * Searches enquiries with optional filters (source, programme, entryPath, status, year, intake) and paging.
     * Callers: Staff/manager enquiry list. FR-ENQ-06, FR-RTE-06.
     */
    @GetMapping
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public PageResponse<EnquiryDto> search(
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String programme,
            @RequestParam(required = false) String entryPath,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String year,
            @RequestParam(required = false) String intake,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Map<String, String> filter = new HashMap<>();
        if (source != null) filter.put("source", source);
        if (programme != null) filter.put("programme", programme);
        if (entryPath != null) filter.put("entryPath", entryPath);
        if (status != null) filter.put("status", status);
        if (year != null) filter.put("year", year);
        if (intake != null) filter.put("intake", intake);
        return enquiryApi.search(filter, page, size);
    }

    /**
     * Returns enquiry counts grouped by source, programme, entryPath, status, campaign, or event.
     * Callers: Staff dashboards and reports. FR-ENQ-06, FR-MKT-04.
     */
    @GetMapping("/statistics")
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public Map<String, Long> statistics(@RequestParam(defaultValue = "source") String groupBy) {
        return enquiryApi.statistics(groupBy);
    }

    /**
     * Returns one enquiry by reference number.
     * Callers: Staff enquiry detail view. FR-ENQ-01, FR-ENQ-06.
     */
    @GetMapping("/{refNo}")
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public EnquiryDto get(@PathVariable String refNo) {
        return enquiryApi.get(refNo);
    }

    /**
     * Returns contact, guardian, and consent details for an enquiry.
     * Callers: Authorized staff/internal callers. FR-ENQ-03, FR-ENQ-07.
     */
    @GetMapping("/{refNo}/contact")
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public ContactDto contact(@PathVariable String refNo) {
        return enquiryApi.contact(refNo);
    }

    /**
     * Updates an enquiry status.
     * Callers: Authorized staff / internal workflows. FR-ENQ-09, FR-RTE-08.
     */
    @PatchMapping("/{refNo}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public void updateStatus(
            @PathVariable String refNo,
            @Valid @RequestBody UpdateEnquiryStatusRequest request) {
        enquiryApi.updateStatus(refNo, request.status());
    }

    /**
     * Matches a pending enquiry (from an IIT outage or free-text submission) to a live IIT programme.
     * Callers: Staff console. FR-ENQ-08.
     */
    @PatchMapping("/{refNo}/programme")
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public EnquiryDto matchProgramme(
            @PathVariable String refNo,
            @Valid @RequestBody UpdateProgrammeMatchRequest request,
            Authentication auth) {
        String actor = auth != null ? auth.getName() : "STAFF";
        Enquiry saved = enquiryService.matchProgramme(refNo, request, actor);
        return new EnquiryDto(
                saved.getRefNo(),
                saved.getStatus(),
                saved.getEntryPath() != null ? saved.getEntryPath().name() : null,
                saved.getProgramme(),
                saved.getSource() != null ? saved.getSource().name() : null,
                saved.getTitle(),
                saved.getFirstName(),
                saved.getMiddleName(),
                saved.getLastName(),
                saved.getAgeGroup(),
                saved.getHelpMessage()
        );
    }
}
