package com.ummm.dev2.enquiry.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.dto.EnquiryStatusRequest;
import com.ummm.dev2.enquiry.dto.EnquiryStatusResponse;
import com.ummm.dev2.enquiry.dto.StartApplicationResponse;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

/**
 * Handles passwordless enquiry status tracking and Start Application using refNo + OTP.
 * Uses canonical phone normalization for SMS OTP matching and returns Dev4's /apply?refNo=...&otpToken=... URL.
 * Callers: EnquiryController (POST /enquiries/status), PortalController (POST /enquiries/{refNo}/start-application).
 * FRs covered: FR-ENQ-09, FR-PORT-04, FR-RTE-08.
 */
@Service
public class EnquiryStatusService {

    private final EnquiryRepository enquiryRepository;
    private final OtpApi otpApi;
    private final AuditApi auditApi;

    /**
     * Constructs EnquiryStatusService with enquiry repository, OtpApi, and AuditApi.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-09, FR-PORT-04.
     */
    public EnquiryStatusService(EnquiryRepository enquiryRepository, OtpApi otpApi, AuditApi auditApi) {
        this.enquiryRepository = enquiryRepository;
        this.otpApi = otpApi;
        this.auditApi = auditApi;
    }

    /**
     * Returns the current status of an enquiry after validating the caller's ENQUIRY_STATUS OTP token.
     * Callers: EnquiryController (POST /api/v1/enquiries/status). FR-ENQ-09.
     */
    @Transactional(readOnly = true)
    public EnquiryStatusResponse trackStatus(EnquiryStatusRequest request) {
        OtpApi.OtpTokenInfo tokenInfo = validatePurpose(request.otpToken(), TokenPurposes.ENQUIRY_STATUS);
        Enquiry enquiry = findByRefOrThrow(request.refNo());
        assertMatchesEnquiryContact(enquiry, tokenInfo);

        return new EnquiryStatusResponse(
                enquiry.getRefNo(),
                enquiry.getStatus(),
                enquiry.getEntryPath() != null ? enquiry.getEntryPath().name() : null,
                enquiry.getProgramme(),
                enquiry.getCreatedAt(),
                enquiry.getUpdatedAt()
        );
    }

    /**
     * Generates Dev4's application start URL (/apply?refNo=...&otpToken=...) after validating a START_APPLICATION OTP token.
     * Entry requirements never block starting an enquiry or application flow (FR-PORT-03, FR-PORT-04, FR-RTE-08).
     * Callers: PortalController (POST /api/v1/enquiries/{refNo}/start-application).
     */
    @Transactional
    public StartApplicationResponse startApplication(String refNo, String otpToken) {
        if (otpToken == null || otpToken.isBlank()) {
            throw new IllegalArgumentException("OTP token is required to start an application.");
        }
        String cleanToken = otpToken.trim();
        OtpApi.OtpTokenInfo tokenInfo = validatePurpose(cleanToken, TokenPurposes.START_APPLICATION);
        Enquiry enquiry = findByRefOrThrow(refNo);
        assertMatchesEnquiryContact(enquiry, tokenInfo);

        String applicationUrl = "/apply?refNo="
                + UriUtils.encodeQueryParam(enquiry.getRefNo(), StandardCharsets.UTF_8)
                + "&otpToken="
                + UriUtils.encodeQueryParam(cleanToken, StandardCharsets.UTF_8);

        auditApi.log("PUBLIC", "ENQUIRY_APPLICATION_STARTED", "ENQUIRY", enquiry.getRefNo(),
                "Start application link issued");
        return new StartApplicationResponse(enquiry.getRefNo(), applicationUrl);
    }

    private OtpApi.OtpTokenInfo validatePurpose(String token, String expectedPurpose) {
        return otpApi.validate(token, expectedPurpose)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Invalid or expired OTP token for " + expectedPurpose));
    }

    private Enquiry findByRefOrThrow(String refNo) {
        if (refNo == null || refNo.isBlank()) {
            throw new IllegalArgumentException("Enquiry reference number is required.");
        }
        return enquiryRepository.findByRefNo(refNo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found: " + refNo));
    }

    private void assertMatchesEnquiryContact(Enquiry enquiry, OtpApi.OtpTokenInfo tokenInfo) {
        String channel = tokenInfo.channel() == null ? "" : tokenInfo.channel().trim().toUpperCase();
        String target = tokenInfo.target() == null ? "" : tokenInfo.target().trim();

        boolean emailMatch = "EMAIL".equals(channel)
                && enquiry.getEmail() != null
                && enquiry.getEmail().equalsIgnoreCase(target);
        boolean phoneMatch = "SMS".equals(channel)
                && PhoneNormalizer.samePhone(enquiry.getPhone(), target);

        if (!emailMatch && !phoneMatch) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "OTP token does not match the registered contact details for this enquiry.");
        }
    }
}
