package com.ummm.dev4.application.service;

import com.ummm.dev1.identity.api.ApplicantAccountApi;
import com.ummm.dev1.identity.api.DraftApi;
import com.ummm.dev1.identity.api.LinkTokenApi;
import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.dto.ApplicationPrefillResponse;
import com.ummm.dev4.application.dto.ApplicationStartRequest;
import com.ummm.dev4.application.dto.ApplicationStartResponse;
import com.ummm.dev4.application.dto.ApplicationSubmitRequest;
import com.ummm.dev4.application.dto.ApplicationSubmitResponse;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.events.Events;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

// Handles application start and submission for DEV04.
@Service
public class ApplicationService {

    // Purpose names from DEV01's TokenPurposes. Confirm both with DEV01.
    private static final String LINK_PURPOSE = TokenPurposes.APPLICATION_LINK;
    private static final String OTP_PURPOSE = TokenPurposes.START_APPLICATION;

    // DEV02's age group value for adults. Any other value is treated as under 18
    // (guardian consent required). Confirm the values with DEV02.
    private static final String ADULT_AGE_GROUP = "18_OR_OVER";

    private final ApplicationRepository applicationRepository;
    private final AuditApi auditApi;
    private final LinkTokenApi linkTokenApi;
    private final OtpApi otpApi;
    private final EnquiryApi enquiryApi;
    private final ApplicationPrefillService applicationPrefillService;
    private final DraftApi draftApi;
    private final ApplicantAccountApi applicantAccountApi;
    private final ApplicationEventPublisher eventPublisher;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            AuditApi auditApi,
            LinkTokenApi linkTokenApi,
            OtpApi otpApi,
            EnquiryApi enquiryApi,
            ApplicationPrefillService applicationPrefillService,
            DraftApi draftApi,
            ApplicantAccountApi applicantAccountApi,
            ApplicationEventPublisher eventPublisher) {
        this.applicationRepository = applicationRepository;
        this.auditApi = auditApi;
        this.linkTokenApi = linkTokenApi;
        this.otpApi = otpApi;
        this.enquiryApi = enquiryApi;
        this.applicationPrefillService = applicationPrefillService;
        this.draftApi = draftApi;
        this.applicantAccountApi = applicantAccountApi;
        this.eventPublisher = eventPublisher;
    }

    // Starts an application for an existing enquiry, or returns the one that already exists.    @Transactional
    public ApplicationStartResponse startApplication(ApplicationStartRequest request) {

        String refNo = request.refNo().trim();

        // The token must prove access to this enquiry before anything else happens.
        verifyAccess(refNo, request.linkToken(), request.otpToken());

        // Reads the enquiry data (404 if the enquiry does not exist).
        ApplicationPrefillResponse prefill = applicationPrefillService.prefill(refNo);

        // One application per enquiry: the applicant who comes back through the link (or an OTP) gets the
        // existing application again instead of an error, so they can continue it (FR-APP-06, FR-APP-10).
        Optional<Application> existing = applicationRepository.findByRefNo(refNo);
        if (existing.isPresent()) {
            Application application = existing.get();
            return new ApplicationStartResponse(
                    application.getId(),
                    application.getRefNo(),
                    application.getStatus(),
                    application.getDocumentStatus(),
                    prefill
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

    // Submits a completed draft (FR-APP-11, 13, 14, 19).
    // Missing documents do not block submission (FR-APP-09).
    @Transactional
    public ApplicationSubmitResponse submitApplication(
            Long applicationId, ApplicationSubmitRequest request) {

        // An unknown ID looks the same as an invalid token, so IDs cannot be probed.
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(ApplicationService::invalidToken);
        String refNo = application.getRefNo();

        verifyAccess(refNo, request.linkToken(), request.otpToken());

        if (!"DRAFT".equals(application.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This application has already been submitted.");
        }

        List<String> missing = application.missingDetails();
        if (!missing.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Complete these details before submitting: " + String.join(", ", missing));
        }

        // Guardian consent must be recorded for under-18 applicants.
        EnquiryApi.EnquiryDto enquiry = enquiryApi.get(refNo);
        if (enquiry == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found.");
        }
        boolean under18 = !ADULT_AGE_GROUP.equals(enquiry.ageGroup());
        if (under18 && !request.guardianConsent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Guardian consent is required for applicants under 18.");
        }

        application.submit(request.privacyNoticeAccepted(), request.guardianConsent());
        applicationRepository.save(application);

        // Creates the applicant account and closes the draft (DEV01).
        applicantAccountApi.createFromApplication(refNo);
        draftApi.markSubmitted(refNo);

        auditApi.log("SYSTEM", "APPLICATION_SUBMITTED", "APPLICATION",
                refNo, "Application submitted");

        // DEV03 and DEV05 react to this event (counsellor notification, lead link).
        eventPublisher.publishEvent(
                new Events.ApplicationSubmitted(application.getId(), refNo));

        return new ApplicationSubmitResponse(
                application.getId(),
                refNo,
                application.getStatus(),
                application.getDocumentStatus(),
                application.getSubmittedAt()
        );
    }

    // Accepts either a link token or an OTP token. No token at all is rejected.
    // Package-private so ApplicationDetailsService can reuse it.
    void verifyAccess(String refNo, String linkToken, String otpToken) {
        if (!hasText(linkToken) && !hasText(otpToken)) {
            throw invalidToken();
        }

        boolean allowed = hasText(linkToken)
                ? isValidLinkToken(refNo, linkToken)
                : isValidOtpToken(refNo, otpToken);

        if (!allowed) {
            throw invalidToken();
        }
    }

    // A link token carries the enquiry reference, so it must match.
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

    private static ResponseStatusException invalidToken() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Invalid or expired token.");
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