package com.ummm.dev2.enquiry.controller;

import com.ummm.dev2.enquiry.dto.StartApplicationResponse;
import com.ummm.dev2.enquiry.service.EnquiryStatusService;
import com.ummm.shared.config.ApiPaths;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public portal controller for starting an application from an existing enquiry using refNo + OTP.
 * Callers: Public status tracking / entry path page. FR-PORT-03, FR-PORT-04, FR-RTE-08.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/enquiries")
public class PortalController {

    private final EnquiryStatusService statusService;

    /**
     * Constructs PortalController with EnquiryStatusService.
     * Callers: Spring MVC and controller tests. FR-PORT-04.
     */
    public PortalController(EnquiryStatusService statusService) {
        this.statusService = statusService;
    }

    /**
     * Issues the application start URL for an enquiry after validating the X-Otp-Token header (START_APPLICATION).
     * Callers: Public portal / status tracking page. FR-PORT-04, FR-RTE-08.
     */
    @PostMapping("/{refNo}/start-application")
    public StartApplicationResponse startApplication(
            @PathVariable String refNo,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken) {
        return statusService.startApplication(refNo, otpToken);
    }
}
