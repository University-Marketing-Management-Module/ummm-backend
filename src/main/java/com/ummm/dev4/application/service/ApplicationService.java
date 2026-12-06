package com.ummm.dev4.application.service;

import com.ummm.dev1.identity.api.LinkTokenApi;
import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.dto.ApplicationPrefillResponse;
import com.ummm.dev4.application.dto.ApplicationStartRequest;
import com.ummm.dev4.application.dto.ApplicationStartResponse;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

// Handles application creation for DEV04.
@Service
public class ApplicationService {

    // Purpose names from DEV01's TokenPurposes. Confirm both with DEV01.
    private static final String LINK_PURPOSE = TokenPurposes.APPLICATION_LINK;
    private static final String OTP_PURPOSE = TokenPurposes.START_APPLICATION;

    private final ApplicationRepository applicationRepository;
    private final AuditApi auditApi;
    private final LinkTokenApi linkTokenApi;
    private final OtpApi otpApi;
    private final EnquiryApi enquiryApi;
    private final ApplicationPrefillService applicationPrefillService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            AuditApi auditApi,
            LinkTokenApi linkTokenApi,
            OtpApi otpApi,
            EnquiryApi enquiryApi,
            ApplicationPrefillService applicationPrefillService) {
        this.applicationRepository = applicationRepository;
        this.auditApi = auditApi;
        this.linkTokenApi = linkTokenApi;
        this.otpApi = otpApi;
        this.enquiryApi = enquiryApi;
        this.applicationPrefillService = applicationPrefillService;
    }

    // Starts an application for an existing enquiry.
    @Transactional
    public ApplicationStartResponse startApplication(ApplicationStartRequest request) {

        String refNo = request.refNo().trim();

        // The token must prove access to this enquiry before anything else happens.
        verifyAccess(refNo, request);

        // Reads the enquiry data (404 if the enquiry does not exist).
        ApplicationPrefillResponse prefill = applicationPrefillService.prefill(refNo);

        // Prevents duplicate applications for the same enquiry.
        if (applicationRepository.findByRefNo(refNo).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An application already exists for this enquiry."
            );
        }

        // Creates and saves a new draft application.
        Application saved = applicationRepository.save(new Application(refNo));

        // Records the successful application creation.
        auditApi.log(
                "SYSTEM",
                "APPLICATION_CREATED",
                "APPLICATION",
                refNo,
                "Application draft created"
        );

        return new ApplicationStartResponse(
                saved.getId(),
                saved.getRefNo(),
                saved.getStatus(),
                saved.getDocumentStatus(),
                prefill
        );
    }

    // Accepts either a link token or an OTP token (the request DTO ensures exactly one).
    private void verifyAccess(String refNo, ApplicationStartRequest request) {
        boolean allowed = hasText(request.linkToken())
                ? isValidLinkToken(refNo, request.linkToken())
                : isValidOtpToken(refNo, request.otpToken());

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid or expired token.");
        }
    }

    // A link token carries the enquiry reference, so it must match the request.
    private boolean isValidLinkToken(String refNo, String linkToken) {
        return linkTokenApi.validate(linkToken, LINK_PURPOSE)
                .filter(info -> info.refNo() != null && refNo.equals(info.refNo().trim()))
                .isPresent();
    }

    // An OTP token only proves an email or phone passed the OTP check, so that
    // email or phone must belong to this enquiry.
    private boolean isValidOtpToken(String refNo, String otpToken) {
        Optional<OtpApi.OtpTokenInfo> info = otpApi.validate(otpToken, OTP_PURPOSE);
        if (info.isEmpty()) {
            return false;
        }

        EnquiryApi.ContactDto contact = enquiryApi.contact(refNo);
        if (contact == null) {
            return false;
        }

        String channel = info.get().channel();
        String target = info.get().target();

        if ("EMAIL".equalsIgnoreCase(channel)) {
            return sameText(target, contact.email());
        }
        if ("SMS".equalsIgnoreCase(channel)) {
            return samePhone(target, contact.phone());
        }
        return false;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static boolean samePhone(String a, String b) {
        return a != null && b != null && a.replace(" ", "").equals(b.replace(" ", ""));
    }
}