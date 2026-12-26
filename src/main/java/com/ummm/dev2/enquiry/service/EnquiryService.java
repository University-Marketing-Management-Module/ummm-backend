package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev2.enquiry.dto.EnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.dto.GuardianRequest;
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

/**
 * Core service that validates and persists public enquiries into PostgreSQL.
 * OTP checking, duplicate-check endpoints, status tracking, and staff endpoints come in a later step.
 * Callers: EnquiryController (POST /api/v1/enquiries). FR-ENQ-01 to FR-ENQ-08.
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
    private final CourseApi courseApi;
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
            CourseApi courseApi,
            AssignmentApi assignmentApi,
            AuditApi auditApi,
            ApplicationEventPublisher eventPublisher) {
        this.enquiryRepository = enquiryRepository;
        this.guardianRepository = guardianRepository;
        this.pendingMatchRepository = pendingMatchRepository;
        this.courseApi = courseApi;
        this.assignmentApi = assignmentApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Validates and saves a public enquiry, creating a guardian row for under-18/parent submissions
     * and a pending_programme_match row if the programme could not be picked from the live list.
     * Calls autoAssign ONLY for NEED_COUNSELLOR, audits via AuditApi, and publishes EnquiryCreated.
     * Note: OTP checking is deferred to a later step.
     * Callers: EnquiryController (POST /api/v1/enquiries). FR-ENQ-01, FR-ENQ-03, FR-ENQ-05 to FR-ENQ-08.
     */
    @Transactional
    public EnquiryCreateResponse createPublicEnquiry(EnquiryCreateRequest request) {
        if (!request.contactConsent()) {
            throw new IllegalArgumentException("Contact consent is required to submit an enquiry.");
        }
        validateGuardianRules(request.ageGroup(), request.guardian());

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
                request.phone().trim(),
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

        if (request.guardian() != null) {
            GuardianRequest g = request.guardian();
            guardianRepository.save(new EnquiryGuardian(
                    saved,
                    g.guardianName().trim(),
                    g.relationship().trim(),
                    g.guardianPhone().trim(),
                    trimToNull(g.guardianEmail()),
                    g.guardianConsent(),
                    g.submittedByParent()
            ));
        }

        if (pendingMatch) {
            pendingMatchRepository.save(new PendingProgrammeMatch(saved, saved.getProgramme()));
        }

        if (saved.getEntryPath() == EntryPath.NEED_COUNSELLOR) {
            Long counsellorId = assignmentApi.autoAssign(saved.getRefNo(), saved.getProgrammeId());
            if (counsellorId != null && STATUS_NEW.equals(saved.getStatus())) {
                saved.setStatus(STATUS_ASSIGNED);
                saved = enquiryRepository.save(saved);
            }
        }

        eventPublisher.publishEvent(new Events.EnquiryCreated(saved.getRefNo(), saved.getEntryPath().name()));
        auditApi.log("PUBLIC", "ENQUIRY_CREATED", "ENQUIRY", saved.getRefNo(),
                "Enquiry saved (entryPath=" + saved.getEntryPath()
                        + ", source=" + saved.getSource()
                        + ", pendingProgrammeMatch=" + pendingMatch + ")");

        return new EnquiryCreateResponse(saved.getRefNo(), saved.getStatus(), pendingMatch, DELETION_NOTICE);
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

        // Programme was not selected from the live catalogue (free text or undecided).
        enquiry.setProgrammeId(null);
        enquiry.setProgramme(programmeName);
        enquiry.setStatus(STATUS_PENDING_MATCH);
        return true;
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
