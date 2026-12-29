package com.ummm.dev2.enquiry.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev2.enquiry.dto.EnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.dto.GuardianRequest;
import com.ummm.dev2.enquiry.dto.StaffEnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.UpdateProgrammeMatchRequest;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import com.ummm.dev2.enquiry.entity.PendingProgrammeMatch;
import com.ummm.dev2.enquiry.repository.EnquiryGuardianRepository;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev2.enquiry.repository.PendingProgrammeMatchRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.api.AssignmentApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.events.Events;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

/**
 * Core service that validates, verifies OTP, and persists enquiries into PostgreSQL.
 * Enforces consent gate, dual-channel OTP verification, Under-18 guardian rules, IIT-outage fallback,
 * shared-contact flagging, conditional auto-assignment (NEED_COUNSELLOR only), EnquiryCreated event, and AuditApi logging.
 * Callers: EnquiryController. FR-ENQ-01 to FR-ENQ-08, FR-RTE-09.
 */
@Service
public class EnquiryService {

    private static final Logger log = LoggerFactory.getLogger(EnquiryService.class);
    static final String DELETION_NOTICE =
            "Enquiry data is automatically deleted after 12 months of inactivity.";
    private static final String UNDER_18 = "UNDER_18";
    private static final String STATUS_NEW = "NEW";
    private static final String STATUS_ASSIGNED = "ASSIGNED";
    private static final String STATUS_PENDING_MATCH = "PENDING_PROGRAMME_MATCH";

    private final EnquiryRepository enquiryRepository;
    private final EnquiryGuardianRepository guardianRepository;
    private final PendingProgrammeMatchRepository pendingMatchRepository;
    private final DuplicateCheckService duplicateCheckService;
    private final CourseApi courseApi;
    private final OtpApi otpApi;
    private final AssignmentApi assignmentApi;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Constructs EnquiryService with enquiry repositories and cross-module api contracts.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-01 to FR-ENQ-08.
     */
    public EnquiryService(
            EnquiryRepository enquiryRepository,
            EnquiryGuardianRepository guardianRepository,
            PendingProgrammeMatchRepository pendingMatchRepository,
            DuplicateCheckService duplicateCheckService,
            CourseApi courseApi,
            OtpApi otpApi,
            AssignmentApi assignmentApi,
            AuditApi auditApi,
            ApplicationEventPublisher eventPublisher) {
        this.enquiryRepository = enquiryRepository;
        this.guardianRepository = guardianRepository;
        this.pendingMatchRepository = pendingMatchRepository;
        this.duplicateCheckService = duplicateCheckService;
        this.courseApi = courseApi;
        this.otpApi = otpApi;
        this.assignmentApi = assignmentApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Validates and saves a public enquiry with dual-channel OTP verification, guardian rules,
     * shared-contact flagging, and IIT-outage fallback. Calls autoAssign ONLY for NEED_COUNSELLOR.
     * Callers: EnquiryController (POST /api/v1/enquiries). FR-ENQ-01 to FR-ENQ-08.
     */
    @Transactional
    public EnquiryCreateResponse createPublicEnquiry(EnquiryCreateRequest request) {
        if (!request.contactConsent()) {
            throw new IllegalArgumentException("Contact consent is required to submit an enquiry.");
        }
        verifyOtpToken(request.emailOtpToken(), "EMAIL", request.email(), TokenPurposes.ENQUIRY_SUBMIT);
        verifyOtpToken(request.phoneOtpToken(), "SMS", request.phone(), TokenPurposes.ENQUIRY_SUBMIT);
        validateGuardianRules(request.ageGroup(), request.guardian());

        String normalizedPhone = PhoneNormalizer.normalize(request.phone());
        if (normalizedPhone.isEmpty()) {
            throw new IllegalArgumentException("Phone number is required.");
        }
        String refNo = "ENQ-" + enquiryRepository.nextRefNumber();
        Enquiry enquiry = new Enquiry(
                refNo,
                request.entryPath(),
                request.source(),
                request.title().trim(),
                request.firstName().trim(),
                request.lastName().trim(),
                request.ageGroup(),
                request.email().trim().toLowerCase(),
                normalizedPhone,
                request.preferredContactMethod(),
                true
        );
        enquiry.setMiddleName(trimToNull(request.middleName()));
        enquiry.setHelpMessage(trimToNull(request.helpMessage()));
        enquiry.setIntake(trimToNull(request.intake()));
        enquiry.setIntakeYear(request.intakeYear());
        enquiry.setCampaignId(trimToNull(request.campaignId()));
        enquiry.setEventId(request.eventId());
        enquiry.setDuplicateOfRefNo(trimToNull(request.duplicateOfRefNo()));
        enquiry.setMarketingConsent(request.marketingConsent());

        boolean pendingMatch = resolveProgramme(enquiry, request.programmeId(), request.programme());
        Enquiry saved = enquiryRepository.save(enquiry);

        saveGuardianIfPresent(saved, request.guardian());
        if (pendingMatch) {
            pendingMatchRepository.save(new PendingProgrammeMatch(saved, saved.getProgramme()));
        }

        duplicateCheckService.flagSharedContacts(saved);
        saved = maybeAutoAssign(saved);

        publishEnquiryCreatedSafely(saved);
        auditApi.log("PUBLIC", "ENQUIRY_CREATED", "ENQUIRY", saved.getRefNo(),
                "Enquiry saved (entryPath=" + saved.getEntryPath()
                        + ", source=" + saved.getSource()
                        + ", pendingProgrammeMatch=" + pendingMatch + ")");

        return new EnquiryCreateResponse(saved.getRefNo(), saved.getStatus(), pendingMatch, DELETION_NOTICE);
    }

    /**
     * Records a staff-entered enquiry (walk-in, telephone, or event) without requiring public OTP tokens.
     * Callers: EnquiryController (POST /api/v1/enquiries/staff). FR-ENQ-06, FR-ENQ-07, FR-ENQ-08, FR-RTE-09.
     */
    @Transactional
    public EnquiryCreateResponse createStaffEnquiry(StaffEnquiryCreateRequest request, String actor) {
        String staffActor = isBlank(actor) ? "STAFF" : actor.trim();
        validateGuardianRules(request.ageGroup(), request.guardian());

        String normalizedPhone = PhoneNormalizer.normalize(request.phone());
        if (normalizedPhone.isEmpty()) {
            throw new IllegalArgumentException("Phone number is required.");
        }
        String refNo = "ENQ-" + enquiryRepository.nextRefNumber();
        Enquiry enquiry = new Enquiry(
                refNo,
                request.entryPath(),
                request.source(),
                request.title().trim(),
                request.firstName().trim(),
                request.lastName().trim(),
                request.ageGroup(),
                request.email().trim().toLowerCase(),
                normalizedPhone,
                request.preferredContactMethod(),
                request.contactConsent()
        );
        enquiry.setMiddleName(trimToNull(request.middleName()));
        enquiry.setHelpMessage(trimToNull(request.helpMessage()));
        enquiry.setIntake(trimToNull(request.intake()));
        enquiry.setIntakeYear(request.intakeYear());
        enquiry.setCampaignId(trimToNull(request.campaignId()));
        enquiry.setEventId(request.eventId());
        enquiry.setMarketingConsent(request.marketingConsent());

        boolean pendingMatch = resolveProgramme(enquiry, request.programmeId(), request.programme());
        Enquiry saved = enquiryRepository.save(enquiry);

        saveGuardianIfPresent(saved, request.guardian());
        if (pendingMatch) {
            pendingMatchRepository.save(new PendingProgrammeMatch(saved, saved.getProgramme()));
        }

        duplicateCheckService.flagSharedContacts(saved);
        saved = maybeAutoAssign(saved);

        publishEnquiryCreatedSafely(saved);
        auditApi.log(staffActor, "ENQUIRY_CREATED_STAFF", "ENQUIRY", saved.getRefNo(),
                "Staff enquiry recorded (source=" + saved.getSource()
                        + ", pendingProgrammeMatch=" + pendingMatch + ")");

        return new EnquiryCreateResponse(saved.getRefNo(), saved.getStatus(), pendingMatch, DELETION_NOTICE);
    }

    /**
     * Matches an enquiry submitted during an IIT outage (or with free-text programme) to a live IIT programme.
     * Callers: EnquiryController (PATCH /api/v1/enquiries/{refNo}/programme). FR-ENQ-08.
     */
    @Transactional
    public Enquiry matchProgramme(String refNo, UpdateProgrammeMatchRequest request, String actor) {
        String staffActor = isBlank(actor) ? "STAFF" : actor.trim();
        Enquiry enquiry = enquiryRepository.findByRefNo(refNo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found: " + refNo));

        String requestedId = request.programmeId().trim();
        CourseApi.CourseDto verified = courseApi.getCourse(requestedId);
        String resolvedId = verified != null && verified.id() != null ? verified.id() : requestedId;
        String resolvedName = verified != null && verified.name() != null
                ? verified.name()
                : request.programmeName().trim();

        enquiry.setProgrammeId(resolvedId);
        enquiry.setProgramme(resolvedName);
        if (STATUS_PENDING_MATCH.equals(enquiry.getStatus())) {
            enquiry.setStatus(STATUS_NEW);
        }
        Enquiry saved = enquiryRepository.save(enquiry);

        PendingProgrammeMatch pending = pendingMatchRepository.findByEnquiryId(saved.getId())
                .orElseGet(() -> new PendingProgrammeMatch(saved, request.programmeName().trim()));
        pending.markMatched(resolvedId);
        pendingMatchRepository.save(pending);

        auditApi.log(staffActor, "ENQUIRY_PROGRAMME_MATCHED", "ENQUIRY", saved.getRefNo(),
                "Matched to programme " + resolvedId + " (" + resolvedName + ")");
        return saved;
    }

    private void verifyOtpToken(String token, String expectedChannel, String expectedTarget, String expectedPurpose) {
        Optional<OtpApi.OtpTokenInfo> infoOpt = otpApi.validate(token, expectedPurpose);
        if (infoOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid or expired " + expectedChannel + " OTP token.");
        }
        OtpApi.OtpTokenInfo info = infoOpt.get();
        if (!expectedChannel.equalsIgnoreCase(info.channel())) {
            throw new IllegalArgumentException("OTP token channel mismatch for " + expectedChannel + ".");
        }
        if (expectedTarget == null || info.target() == null) {
            throw new IllegalArgumentException("OTP token does not match the provided " + expectedChannel.toLowerCase() + ".");
        }
        boolean targetMatches = "SMS".equalsIgnoreCase(expectedChannel)
                ? PhoneNormalizer.samePhone(expectedTarget, info.target())
                : expectedTarget.trim().equalsIgnoreCase(info.target().trim());
        if (!targetMatches) {
            throw new IllegalArgumentException("OTP token does not match the provided " + expectedChannel.toLowerCase() + ".");
        }
    }

    private void saveGuardianIfPresent(Enquiry saved, GuardianRequest g) {
        if (g == null) {
            return;
        }
        guardianRepository.save(new EnquiryGuardian(
                saved,
                g.guardianName().trim(),
                g.relationship().trim(),
                PhoneNormalizer.normalize(g.guardianPhone()),
                trimToNull(g.guardianEmail()),
                g.guardianConsent(),
                g.submittedByParent()
        ));
    }

    private Enquiry maybeAutoAssign(Enquiry saved) {
        if (saved.getEntryPath() != EntryPath.NEED_COUNSELLOR) {
            return saved;
        }
        Long counsellorId = assignmentApi.autoAssign(saved.getRefNo(), saved.getProgrammeId());
        if (counsellorId != null && STATUS_NEW.equals(saved.getStatus())) {
            saved.setStatus(STATUS_ASSIGNED);
            return enquiryRepository.save(saved);
        }
        return saved;
    }

    private void validateGuardianRules(String ageGroup, GuardianRequest guardian) {
        if (UNDER_18.equals(ageGroup)) {
            if (guardian == null) {
                throw new IllegalArgumentException("Guardian details are required for under-18 enquiries.");
            }
            if (!guardian.guardianConsent()) {
                throw new IllegalArgumentException("Guardian consent is required for under-18 enquiries.");
            }
            if (isBlank(guardian.guardianName()) || isBlank(guardian.relationship()) || isBlank(guardian.guardianPhone())) {
                throw new IllegalArgumentException("Guardian name, relationship, and phone are required for under-18 enquiries.");
            }
        } else if (guardian != null && guardian.submittedByParent() && !guardian.guardianConsent()) {
            throw new IllegalArgumentException("Guardian consent is required for parent-submitted enquiries.");
        }
    }

    private boolean resolveProgramme(Enquiry enquiry, String rawProgrammeId, String rawProgrammeName) {
        String programmeId = trimToNull(rawProgrammeId);
        String programmeName = trimToNull(rawProgrammeName);

        if (programmeId != null) {
            try {
                CourseApi.CourseDto live = courseApi.getCourse(programmeId);
                enquiry.setProgrammeId(live != null && live.id() != null ? live.id() : programmeId);
                enquiry.setProgramme(live != null && live.name() != null ? live.name() : programmeName);
                enquiry.setStatus(STATUS_NEW);
                return false;
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                    throw ex;
                }
                log.warn("IIT unavailable while checking programme {}; saving pending match", programmeId);
                enquiry.setProgrammeId(null);
                enquiry.setProgramme(programmeName != null ? programmeName : programmeId);
                enquiry.setStatus(STATUS_PENDING_MATCH);
                return true;
            } catch (RuntimeException ex) {
                String reason = ex.getMessage() != null ? ex.getMessage() : "IIT API error";
                eventPublisher.publishEvent(new Events.IitApiFailed("/courses/" + programmeId, reason));
                enquiry.setProgrammeId(null);
                enquiry.setProgramme(programmeName != null ? programmeName : programmeId);
                enquiry.setStatus(STATUS_PENDING_MATCH);
                return true;
            }
        }

        enquiry.setProgrammeId(null);
        enquiry.setProgramme(programmeName);
        enquiry.setStatus(STATUS_PENDING_MATCH);
        return true;
    }

    private void publishEnquiryCreatedSafely(Enquiry saved) {
        try {
            eventPublisher.publishEvent(new Events.EnquiryCreated(saved.getRefNo(), saved.getEntryPath().name()));
        } catch (RuntimeException ex) {
            log.warn("Enquiry {} was saved, but EnquiryCreated listener failed (for example SMTP unavailable): {}",
                    saved.getRefNo(), ex.getMessage());
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
