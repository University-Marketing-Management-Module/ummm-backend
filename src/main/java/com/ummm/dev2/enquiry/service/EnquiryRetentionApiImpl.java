package com.ummm.dev2.enquiry.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import com.ummm.dev2.enquiry.entity.PendingProgrammeMatch;
import com.ummm.dev2.enquiry.repository.EnquiryGuardianRepository;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev2.enquiry.repository.PendingProgrammeMatchRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.api.RetentionApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

/**
 * Implements Dev1's shared {@link RetentionApi} for 12-month enquiry data retention.
 * Purpose: allows the scheduled retention job to find inactive enquiries, export them as JSON, delete them, and restore them from archive.
 * Callers: Dev1 retention job only. FR-ENQ-01 (12-month retention policy).
 */
@Service
public class EnquiryRetentionApiImpl implements RetentionApi {

    private final EnquiryRepository enquiryRepository;
    private final EnquiryGuardianRepository guardianRepository;
    private final PendingProgrammeMatchRepository pendingMatchRepository;
    private final AuditApi auditApi;
    private final ObjectMapper objectMapper;

    /**
     * Constructs EnquiryRetentionApiImpl with enquiry repositories, AuditApi, and Jackson ObjectMapper.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-01.
     */
    public EnquiryRetentionApiImpl(
            EnquiryRepository enquiryRepository,
            EnquiryGuardianRepository guardianRepository,
            PendingProgrammeMatchRepository pendingMatchRepository,
            AuditApi auditApi,
            ObjectMapper objectMapper) {
        this.enquiryRepository = enquiryRepository;
        this.guardianRepository = guardianRepository;
        this.pendingMatchRepository = pendingMatchRepository;
        this.auditApi = auditApi;
        this.objectMapper = objectMapper;
    }

    /**
     * Finds reference numbers of enquiries last updated before the retention cutoff.
     * Callers: Dev1 retention job. FR-ENQ-01.
     */
    @Override
    @Transactional(readOnly = true)
    public List<String> findInactive(Instant cutoff) {
        return enquiryRepository.findByUpdatedAtBefore(cutoff).stream()
                .map(Enquiry::getRefNo)
                .toList();
    }

    /**
     * Exports an enquiry, its guardian (if any), and pending programme match (if any) as a JSON archive payload.
     * Callers: Dev1 retention job. FR-ENQ-01.
     */
    @Override
    @Transactional(readOnly = true)
    public String export(String id) {
        Enquiry enquiry = findByRefOrThrow(id);
        EnquiryGuardian guardian = guardianRepository.findByEnquiryId(enquiry.getId()).orElse(null);
        PendingProgrammeMatch pending = pendingMatchRepository.findByEnquiryId(enquiry.getId()).orElse(null);

        ArchivedEnquiry archive = new ArchivedEnquiry(
                enquiry.getRefNo(),
                enquiry.getStatus(),
                enquiry.getEntryPath().name(),
                enquiry.getTitle(),
                enquiry.getFirstName(),
                enquiry.getMiddleName(),
                enquiry.getLastName(),
                enquiry.getAgeGroup(),
                enquiry.getEmail(),
                enquiry.getPhone(),
                enquiry.getPreferredContactMethod(),
                enquiry.getSource().name(),
                enquiry.getProgrammeId(),
                enquiry.getProgramme(),
                enquiry.getIntake(),
                enquiry.getIntakeYear(),
                enquiry.getHelpMessage(),
                enquiry.getCampaignId(),
                enquiry.getEventId(),
                enquiry.getDuplicateOfRefNo(),
                enquiry.isContactConsent(),
                enquiry.isMarketingConsent(),
                guardian != null ? new ArchivedGuardian(
                        guardian.getGuardianName(),
                        guardian.getRelationship(),
                        guardian.getGuardianPhone(),
                        guardian.getGuardianEmail(),
                        guardian.isGuardianConsent(),
                        guardian.isSubmittedByParent()
                ) : null,
                pending != null ? new ArchivedPendingMatch(
                        pending.getEnteredProgramme(),
                        pending.getMatchedProgrammeId()
                ) : null
        );

        try {
            return objectMapper.writeValueAsString(archive);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to export enquiry " + enquiry.getRefNo(), ex);
        }
    }

    /**
     * Permanently deletes an inactive enquiry (cascading to guardian and pending match rows) and records an audit entry.
     * Callers: Dev1 retention job. FR-ENQ-01.
     */
    @Override
    @Transactional
    public void delete(String id) {
        Enquiry enquiry = findByRefOrThrow(id);
        enquiryRepository.delete(enquiry);
        auditApi.log("SYSTEM", "ENQUIRY_RETENTION_DELETED", "ENQUIRY", enquiry.getRefNo(),
                "Deleted by 12-month retention policy");
    }

    /**
     * Restores an archived enquiry from its JSON export payload and records an audit entry.
     * Callers: Dev1 retention restore endpoint. FR-ENQ-01.
     */
    @Override
    @Transactional
    public void restore(String payload) {
        ArchivedEnquiry archive;
        try {
            archive = objectMapper.readValue(payload, ArchivedEnquiry.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Invalid archived enquiry payload", ex);
        }

        if (enquiryRepository.existsByRefNo(archive.refNo())) {
            throw new IllegalArgumentException("Enquiry already exists: " + archive.refNo());
        }

        Enquiry enquiry = new Enquiry(
                archive.refNo(),
                EntryPath.valueOf(archive.entryPath()),
                SourceType.valueOf(archive.source()),
                archive.title(),
                archive.firstName(),
                archive.lastName(),
                archive.ageGroup(),
                archive.email(),
                archive.phone(),
                archive.preferredContactMethod(),
                archive.contactConsent()
        );
        enquiry.setStatus(archive.status());
        enquiry.setMiddleName(archive.middleName());
        enquiry.setProgrammeId(archive.programmeId());
        enquiry.setProgramme(archive.programme());
        enquiry.setIntake(archive.intake());
        enquiry.setIntakeYear(archive.intakeYear());
        enquiry.setHelpMessage(archive.helpMessage());
        enquiry.setCampaignId(archive.campaignId());
        enquiry.setEventId(archive.eventId());
        enquiry.setDuplicateOfRefNo(archive.duplicateOfRefNo());
        enquiry.setMarketingConsent(archive.marketingConsent());
        Enquiry saved = enquiryRepository.save(enquiry);

        if (archive.guardian() != null) {
            ArchivedGuardian g = archive.guardian();
            guardianRepository.save(new EnquiryGuardian(
                    saved, g.guardianName(), g.relationship(), g.guardianPhone(),
                    g.guardianEmail(), g.guardianConsent(), g.submittedByParent()));
        }

        if (archive.pendingMatch() != null) {
            PendingProgrammeMatch pending = new PendingProgrammeMatch(saved, archive.pendingMatch().enteredProgramme());
            if (archive.pendingMatch().matchedProgrammeId() != null) {
                pending.markMatched(archive.pendingMatch().matchedProgrammeId());
            }
            pendingMatchRepository.save(pending);
        }

        auditApi.log("SYSTEM", "ENQUIRY_RETENTION_RESTORED", "ENQUIRY", saved.getRefNo(),
                "Restored from retention archive");
    }

    private Enquiry findByRefOrThrow(String refNo) {
        if (refNo == null || refNo.isBlank()) {
            throw new IllegalArgumentException("Enquiry reference number is required.");
        }
        return enquiryRepository.findByRefNo(refNo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found: " + refNo));
    }

    private record ArchivedEnquiry(
            String refNo,
            String status,
            String entryPath,
            String title,
            String firstName,
            String middleName,
            String lastName,
            String ageGroup,
            String email,
            String phone,
            String preferredContactMethod,
            String source,
            String programmeId,
            String programme,
            String intake,
            Integer intakeYear,
            String helpMessage,
            String campaignId,
            Long eventId,
            String duplicateOfRefNo,
            boolean contactConsent,
            boolean marketingConsent,
            ArchivedGuardian guardian,
            ArchivedPendingMatch pendingMatch
    ) {}

    private record ArchivedGuardian(
            String guardianName,
            String relationship,
            String guardianPhone,
            String guardianEmail,
            boolean guardianConsent,
            boolean submittedByParent
    ) {}

    private record ArchivedPendingMatch(
            String enteredProgramme,
            String matchedProgrammeId
    ) {}
}
