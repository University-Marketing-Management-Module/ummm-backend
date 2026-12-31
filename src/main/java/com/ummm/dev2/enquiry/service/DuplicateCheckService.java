package com.ummm.dev2.enquiry.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev2.enquiry.dto.DuplicateCheckRequest;
import com.ummm.dev2.enquiry.dto.DuplicateCheckResponse;
import com.ummm.dev2.enquiry.dto.EnquirySummaryDto;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.api.FlagApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Checks prospective enquiries for exact duplicates (same email and normalized phone) and shared-contact cases.
 * Requires valid OTP proof matching the email or phone before returning personal details on an exact match.
 * Callers: EnquiryController (POST /enquiries/duplicate-check), EnquiryService. FR-ENQ-02.
 */
@Service
public class DuplicateCheckService {

    private final EnquiryRepository enquiryRepository;
    private final OtpApi otpApi;
    private final FlagApi flagApi;
    private final AuditApi auditApi;

    /**
     * Constructs DuplicateCheckService with enquiry persistence and cross-module OtpApi, FlagApi, and AuditApi contracts.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-02.
     */
    public DuplicateCheckService(
            EnquiryRepository enquiryRepository,
            OtpApi otpApi,
            FlagApi flagApi,
            AuditApi auditApi) {
        this.enquiryRepository = enquiryRepository;
        this.otpApi = otpApi;
        this.flagApi = flagApi;
        this.auditApi = auditApi;
    }

    /**
     * Checks duplicate/shared contact state using only the request body token (if any).
     * Callers: unit tests and internal callers. FR-ENQ-02.
     */
    @Transactional(readOnly = true)
    public DuplicateCheckResponse check(DuplicateCheckRequest request) {
        return check(request, null);
    }

    /**
     * Checks whether the supplied email and phone match an existing enquiry or share contact details.
     * Personal details (refNo + existingDetails) are returned ONLY when valid OTP proof for that email or phone is supplied.
     * Callers: EnquiryController (POST /enquiries/duplicate-check). FR-ENQ-02.
     */
    @Transactional(readOnly = true)
    public DuplicateCheckResponse check(DuplicateCheckRequest request, String headerOtpToken) {
        String email = normalizeEmail(request.email());
        String phone = PhoneNormalizer.normalize(request.phone());
        String rawPhone = request.phone() == null ? "" : request.phone().trim();

        List<Enquiry> candidates = enquiryRepository.findByEmailOrPhoneCandidates(email, phone, rawPhone);
        List<Enquiry> exactMatches = candidates.stream()
                .filter(e -> email.equalsIgnoreCase(normalizeEmail(e.getEmail()))
                        && PhoneNormalizer.samePhone(e.getPhone(), phone))
                .toList();

        if (!exactMatches.isEmpty()) {
            Enquiry latest = exactMatches.stream()
                    .max(Comparator.comparing(e -> e.getCreatedAt() != null ? e.getCreatedAt() : Instant.EPOCH))
                    .orElse(exactMatches.get(0));

            String token = firstNonBlank(request.otpToken(), headerOtpToken);
            if (!hasValidOtpForContact(token, email, phone)) {
                return new DuplicateCheckResponse(true, false, true, null, null);
            }
            return new DuplicateCheckResponse(true, false, false, latest.getRefNo(), toSummary(latest));
        }

        boolean shared = candidates.stream()
                .anyMatch(e -> email.equalsIgnoreCase(normalizeEmail(e.getEmail()))
                        || PhoneNormalizer.samePhone(e.getPhone(), phone));
        if (shared) {
            return new DuplicateCheckResponse(false, true, false, null, null);
        }

        return new DuplicateCheckResponse(false, false, false, null, null);
    }

    /**
     * Raises shared-contact flags in Dev5 for any existing enquiry sharing the new enquiry's email or normalized phone.
     * Skips exact duplicate links explicitly acknowledged via {@code duplicateOfRefNo}.
     * Callers: EnquiryService after saving a new enquiry. FR-ENQ-02.
     */
    public void flagSharedContacts(Enquiry saved) {
        String email = normalizeEmail(saved.getEmail());
        String phone = PhoneNormalizer.normalize(saved.getPhone());

        List<Enquiry> candidates = enquiryRepository.findByEmailOrPhoneCandidates(email, phone, saved.getPhone());
        for (Enquiry other : candidates) {
            if (other.getRefNo().equals(saved.getRefNo())) {
                continue;
            }
            if (saved.getDuplicateOfRefNo() != null && saved.getDuplicateOfRefNo().equals(other.getRefNo())) {
                continue;
            }

            boolean sameEmail = email.equalsIgnoreCase(normalizeEmail(other.getEmail()));
            boolean samePhone = PhoneNormalizer.samePhone(other.getPhone(), phone);
            if (!sameEmail && !samePhone) {
                continue;
            }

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
     * Callers: DuplicateCheckService. FR-ENQ-01, FR-ENQ-02.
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

    private boolean hasValidOtpForContact(String token, String normalizedEmail, String normalizedPhone) {
        if (token == null || token.isBlank()) {
            return false;
        }
        Optional<OtpApi.OtpTokenInfo> infoOpt = otpApi.validate(token.trim(), null);
        if (infoOpt.isEmpty()) {
            return false;
        }
        OtpApi.OtpTokenInfo info = infoOpt.get();
        String channel = info.channel() == null ? "" : info.channel().trim().toUpperCase();
        String target = info.target() == null ? "" : info.target().trim();

        if ("EMAIL".equals(channel)) {
            return normalizedEmail.equalsIgnoreCase(target);
        }
        if ("SMS".equals(channel)) {
            return PhoneNormalizer.samePhone(normalizedPhone, target);
        }
        return false;
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        if (second != null && !second.isBlank()) {
            return second.trim();
        }
        return null;
    }
}
