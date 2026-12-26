package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.dto.DuplicateCheckRequest;
import com.ummm.dev2.enquiry.dto.DuplicateCheckResponse;
import com.ummm.dev2.enquiry.dto.EnquirySummaryDto;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.api.FlagApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Checks prospective enquiries for exact duplicates (same email and phone) and shared-contact cases.
 * Purpose: lets applicants reuse existing details on exact match, and flags shared-contact cases via Dev5's FlagApi.
 * Callers: EnquiryController (POST /enquiries/duplicate-check), EnquiryService. FR-ENQ-02.
 */
@Service
public class DuplicateCheckService {

    private final EnquiryRepository enquiryRepository;
    private final FlagApi flagApi;
    private final AuditApi auditApi;

    /**
     * Constructs DuplicateCheckService with enquiry persistence and cross-module FlagApi/AuditApi contracts.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-02.
     */
    public DuplicateCheckService(EnquiryRepository enquiryRepository, FlagApi flagApi, AuditApi auditApi) {
        this.enquiryRepository = enquiryRepository;
        this.flagApi = flagApi;
        this.auditApi = auditApi;
    }

    /**
     * Checks whether the supplied email and phone match an existing enquiry or share contact details with another record.
     * Callers: EnquiryController (POST /enquiries/duplicate-check). FR-ENQ-02.
     */
    @Transactional(readOnly = true)
    public DuplicateCheckResponse check(DuplicateCheckRequest request) {
        String email = normalizeEmail(request.email());
        String phone = normalizePhone(request.phone());

        List<Enquiry> exactMatches = enquiryRepository.findByEmailIgnoreCaseAndPhone(email, phone);
        if (!exactMatches.isEmpty()) {
            Enquiry latest = exactMatches.stream()
                    .max(Comparator.comparing(e -> e.getCreatedAt() != null ? e.getCreatedAt() : java.time.Instant.EPOCH))
                    .orElse(exactMatches.get(0));
            return new DuplicateCheckResponse(true, false, latest.getRefNo(), toSummary(latest));
        }

        List<Enquiry> sharedMatches = enquiryRepository.findByEmailIgnoreCaseOrPhone(email, phone);
        if (!sharedMatches.isEmpty()) {
            Enquiry first = sharedMatches.get(0);
            return new DuplicateCheckResponse(false, true, first.getRefNo(), null);
        }

        return new DuplicateCheckResponse(false, false, null, null);
    }

    /**
     * Raises shared-contact flags in Dev5 for any existing enquiry sharing the new enquiry's email or phone.
     * Skips exact duplicate links explicitly acknowledged by the applicant via {@code duplicateOfRefNo}.
     * Callers: EnquiryService after saving a new enquiry. FR-ENQ-02.
     */
    public void flagSharedContacts(Enquiry saved) {
        String email = normalizeEmail(saved.getEmail());
        String phone = normalizePhone(saved.getPhone());

        List<Enquiry> candidates = enquiryRepository.findByEmailIgnoreCaseOrPhone(email, phone);
        for (Enquiry other : candidates) {
            if (other.getRefNo().equals(saved.getRefNo())) {
                continue;
            }
            if (saved.getDuplicateOfRefNo() != null && saved.getDuplicateOfRefNo().equals(other.getRefNo())) {
                continue;
            }

            boolean sameEmail = other.getEmail() != null && other.getEmail().equalsIgnoreCase(email);
            boolean samePhone = other.getPhone() != null && other.getPhone().equals(phone);
            String reason;
            if (sameEmail && samePhone) {
                reason = "Shared email and phone with existing enquiry " + other.getRefNo();
            } else if (sameEmail) {
                reason = "Shared email address with existing enquiry " + other.getRefNo();
            } else {
                reason = "Shared phone number with existing enquiry " + other.getRefNo();
            }

            Long flagId = flagApi.raise(saved.getRefNo(), other.getRefNo(), reason);
            auditApi.log("SYSTEM", "SHARED_CONTACT_FLAGGED", "ENQUIRY", saved.getRefNo(),
                    "Flag " + flagId + " raised against " + other.getRefNo() + ": " + reason);
        }
    }

    /**
     * Converts an {@link Enquiry} entity to a safe summary DTO without restricted identity fields.
     * Callers: DuplicateCheckService, EnquiryService, EnquiryController. FR-ENQ-01, FR-ENQ-02.
     */
    public static EnquirySummaryDto toSummary(Enquiry e) {
        return new EnquirySummaryDto(
                e.getRefNo(),
                e.getStatus(),
                e.getEntryPath() != null ? e.getEntryPath().name() : null,
                e.getProgrammeId(),
                e.getProgramme(),
                e.getSource() != null ? e.getSource().name() : null,
                e.getTitle(),
                e.getFirstName(),
                e.getMiddleName(),
                e.getLastName(),
                e.getAgeGroup(),
                e.getHelpMessage()
        );
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private static String normalizePhone(String phone) {
        return phone == null ? "" : phone.trim();
    }
}
