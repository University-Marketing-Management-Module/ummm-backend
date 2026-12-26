package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import com.ummm.dev2.enquiry.repository.EnquiryGuardianRepository;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import com.ummm.shared.response.PageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Database-backed implementation of {@link EnquiryApi} replacing the Sprint 1 in-memory stub.
 * Purpose: serves live enquiry queries and status updates to Dev1, Dev3, Dev4, and Dev5 using PostgreSQL repositories.
 * Signatures in {@link EnquiryApi} are kept unchanged.
 * Callers: Dev1 (recipient resolution), Dev3 (leads), Dev4 (applications/marketing), Dev5 (routing/manager list/registration).
 * FRs covered: FR-ENQ-01 to FR-ENQ-09, FR-ENQ-10.
 */
@Service
public class EnquiryApiImpl implements EnquiryApi {

    private final EnquiryRepository enquiryRepository;
    private final EnquiryGuardianRepository guardianRepository;
    private final AuditApi auditApi;

    /**
     * Constructs the database-backed EnquiryApi implementation.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-01.
     */
    public EnquiryApiImpl(
            EnquiryRepository enquiryRepository,
            EnquiryGuardianRepository guardianRepository,
            AuditApi auditApi) {
        this.enquiryRepository = enquiryRepository;
        this.guardianRepository = guardianRepository;
        this.auditApi = auditApi;
    }

    /**
     * Returns one enquiry by reference number from PostgreSQL, or 404 if not found.
     * Callers: Dev3 (lead details), Dev4 (application prefill), Dev5 (manager view). FR-ENQ-01, FR-ENQ-06.
     */
    @Override
    @Transactional(readOnly = true)
    public EnquiryDto get(String refNo) {
        Enquiry enquiry = findOrThrow(refNo);
        return toDto(enquiry);
    }

    /**
     * Returns contact, guardian, and consent details for an enquiry from PostgreSQL, or 404 if not found.
     * Callers: Dev1 (RecipientApiImpl), Dev3 (Notification/Lead), Dev5 (Flag/Manager console). FR-ENQ-03, FR-ENQ-07.
     */
    @Override
    @Transactional(readOnly = true)
    public ContactDto contact(String refNo) {
        Enquiry enquiry = findOrThrow(refNo);
        EnquiryGuardian guardian = guardianRepository.findByEnquiryId(enquiry.getId()).orElse(null);

        return new ContactDto(
                enquiry.getEmail(),
                enquiry.getPhone(),
                enquiry.getPreferredContactMethod(),
                guardian != null ? guardian.getGuardianName() : null,
                guardian != null ? guardian.getGuardianPhone() : null,
                enquiry.isContactConsent(),
                enquiry.isMarketingConsent(),
                guardian != null && guardian.isGuardianConsent()
        );
    }

    /**
     * Searches stored enquiries using optional filters (source, programme, entryPath, status, year, intake) and paging.
     * Callers: Dev5 (manager enquiry list and CSV export). FR-ENQ-06, FR-RTE-06.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<EnquiryDto> search(Map<String, String> filter, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? 20 : size;
        Map<String, String> safeFilter = filter == null ? Map.of() : filter;

        List<EnquiryDto> matched = enquiryRepository.findAll().stream()
                .filter(e -> matches(e.getSource() != null ? e.getSource().name() : null, safeFilter.get("source")))
                .filter(e -> matches(e.getProgramme(), safeFilter.get("programme")))
                .filter(e -> matches(e.getEntryPath() != null ? e.getEntryPath().name() : null, safeFilter.get("entryPath")))
                .filter(e -> matches(e.getStatus(), safeFilter.get("status")))
                .filter(e -> matches(e.getIntake(), safeFilter.get("intake")))
                .filter(e -> matchesYear(e.getIntakeYear(), safeFilter.get("year")))
                .sorted(Comparator.comparing(Enquiry::getRefNo))
                .map(EnquiryApiImpl::toDto)
                .toList();

        int fromIndex = Math.min(safePage * safeSize, matched.size());
        int toIndex = Math.min(fromIndex + safeSize, matched.size());
        return new PageResponse<>(matched.subList(fromIndex, toIndex), safePage, safeSize, matched.size());
    }

    /**
     * Persists a staff-entered enquiry (walk-in, telephone, or event) using the shared sequence, audits it, and returns refNo.
     * Callers: Dev5 (staff enquiry intake). FR-ENQ-06, FR-RTE-09.
     */
    @Override
    @Transactional
    public String createByStaff(Map<String, Object> request) {
        Map<String, Object> data = request == null ? Map.of() : request;
        String refNo = "ENQ-" + enquiryRepository.nextRefNumber();

        EntryPath entryPath = parseEntryPath(data.get("entryPath"));
        SourceType source = parseSourceType(data.get("source"));

        Enquiry enquiry = new Enquiry(
                refNo,
                entryPath,
                source,
                stringOrDefault(data.get("title"), "Mr"),
                stringOrDefault(data.get("firstName"), "Staff"),
                stringOrDefault(data.get("lastName"), "Enquirer"),
                stringOrDefault(data.get("ageGroup"), "18_OR_OVER"),
                stringOrDefault(data.get("email"), "staff.enquirer@example.com").toLowerCase(),
                stringOrDefault(data.get("phone"), "+94770000001"),
                stringOrDefault(data.get("preferredContactMethod"), "PHONE"),
                booleanOrDefault(data.get("contactConsent"), true)
        );
        enquiry.setMiddleName(stringOrNull(data.get("middleName")));
        enquiry.setProgrammeId(stringOrNull(data.get("programmeId")));
        enquiry.setProgramme(stringOrNull(data.get("programme")));
        enquiry.setHelpMessage(stringOrNull(data.get("helpMessage")));
        enquiry.setMarketingConsent(booleanOrDefault(data.get("marketingConsent"), false));
        enquiry.setStatus(stringOrDefault(data.get("status"), "NEW"));

        Enquiry saved = enquiryRepository.save(enquiry);
        auditApi.log("STAFF", "ENQUIRY_CREATED", "ENQUIRY", saved.getRefNo(),
                "Staff enquiry created (source=" + source + ")");
        return saved.getRefNo();
    }

    /**
     * Updates the status of a stored enquiry in PostgreSQL and records an audit entry.
     * Callers: Dev4 (application updates), Dev5 (rejection / routing). FR-ENQ-09, FR-RTE-08.
     */
    @Override
    @Transactional
    public void updateStatus(String refNo, String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status is required.");
        }
        Enquiry enquiry = findOrThrow(refNo);
        enquiry.setStatus(status.trim());
        enquiryRepository.save(enquiry);

        auditApi.log("SYSTEM", "ENQUIRY_STATUS_CHANGED", "ENQUIRY", enquiry.getRefNo(),
                "Status changed to " + status.trim());
    }

    /**
     * Returns enquiry counts grouped by source, programme, entryPath, status, campaign, or event from PostgreSQL.
     * Callers: Dev4 (marketing dashboards), Dev5 (manager statistics). FR-ENQ-06, FR-MKT-04.
     */
    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> statistics(String groupBy) {
        String key = (groupBy == null || groupBy.isBlank()) ? "source" : groupBy.trim().toLowerCase();
        return enquiryRepository.findAll().stream()
                .collect(Collectors.groupingBy(
                        e -> switch (key) {
                            case "programme" -> nonNullKey(e.getProgramme());
                            case "entrypath", "entry_path" -> e.getEntryPath() != null ? e.getEntryPath().name() : "UNKNOWN";
                            case "status" -> nonNullKey(e.getStatus());
                            case "campaign", "campaignid", "campaign_id" -> nonNullKey(e.getCampaignId());
                            case "event", "eventid", "event_id" -> e.getEventId() != null ? String.valueOf(e.getEventId()) : "UNKNOWN";
                            default -> e.getSource() != null ? e.getSource().name() : "UNKNOWN";
                        },
                        LinkedHashMap::new,
                        Collectors.counting()
                ));
    }

    private Enquiry findOrThrow(String refNo) {
        if (refNo == null || refNo.isBlank()) {
            throw new IllegalArgumentException("Enquiry reference number is required.");
        }
        return enquiryRepository.findByRefNo(refNo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found: " + refNo));
    }

    private static EnquiryDto toDto(Enquiry e) {
        return new EnquiryDto(
                e.getRefNo(),
                e.getStatus(),
                e.getEntryPath() != null ? e.getEntryPath().name() : null,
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

    private static EntryPath parseEntryPath(Object value) {
        String raw = stringOrNull(value);
        if (raw == null) {
            return EntryPath.NEED_COUNSELLOR;
        }
        try {
            return EntryPath.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return EntryPath.NEED_COUNSELLOR;
        }
    }

    private static SourceType parseSourceType(Object value) {
        String raw = stringOrNull(value);
        if (raw == null) {
            return SourceType.WALK_IN;
        }
        try {
            return SourceType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return SourceType.WALK_IN;
        }
    }

    private static boolean matches(String actual, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        return actual != null && actual.equalsIgnoreCase(expected.trim());
    }

    private static boolean matchesYear(Integer actualYear, String expectedYear) {
        if (expectedYear == null || expectedYear.isBlank()) {
            return true;
        }
        return actualYear != null && String.valueOf(actualYear).equals(expectedYear.trim());
    }

    private static String stringOrDefault(Object value, String fallback) {
        String str = stringOrNull(value);
        return str != null ? str : fallback;
    }

    private static String stringOrNull(Object value) {
        if (value == null) {
            return null;
        }
        String str = value.toString().trim();
        return str.isEmpty() ? null : str;
    }

    private static boolean booleanOrDefault(Object value, boolean fallback) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof String s && !s.isBlank()) {
            return Boolean.parseBoolean(s.trim());
        }
        return fallback;
    }

    private static String nonNullKey(String value) {
        return (value == null || value.isBlank()) ? "UNKNOWN" : value;
    }
}
