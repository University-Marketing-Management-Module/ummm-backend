package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.response.PageResponse;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * STUB: Sprint 1 in-memory implementation of {@link EnquiryApi} with seeded sample data.
 * Purpose: lets other modules (Dev1, Dev3, Dev4, Dev5) code against real EnquiryApi contracts before DB persistence is built.
 * Callers: Dev1 (recipient resolution), Dev3 (leads), Dev4 (applications/marketing), Dev5 (routing/manager list/registration).
 * FRs covered: FR-ENQ-01 to FR-ENQ-07, FR-ENQ-10.
 * Replace with database-backed service calls in Sprint 2+. Owner: Dev2.
 */
@Service
public class EnquiryApiImpl implements EnquiryApi {

    private static final String DEFAULT_STATUS = "NEW";
    private static final String DEFAULT_ENTRY_PATH = "NEED_COUNSELLOR";
    private static final String DEFAULT_PROGRAMME = "BSc Computer Science";
    private static final String DEFAULT_SOURCE = "WEB";
    private static final String DEFAULT_AGE_GROUP = "18_OR_OVER";

    private final AuditApi auditApi;
    private final Map<String, StubRecord> store = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(1043);

    private record StubRecord(EnquiryDto enquiry, ContactDto contact) {}

    /**
     * Creates the Sprint 1 EnquiryApi stub pre-populated with sample adult and under-18 enquiries.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-01, FR-ENQ-07.
     */
    public EnquiryApiImpl(AuditApi auditApi) {
        this.auditApi = auditApi;
        seedSamples();
    }

    /**
     * Returns one enquiry by reference number, falling back to a sample DTO if unknown so Sprint 1 callers are never blocked.
     * Callers: Dev3 (lead details), Dev4 (application prefill), Dev5 (manager view). FR-ENQ-01, FR-ENQ-06.
     */
    @Override
    public EnquiryDto get(String refNo) {
        String normalized = requireRefNo(refNo);
        StubRecord record = store.get(normalized);
        return record != null ? record.enquiry() : fallbackEnquiry(normalized);
    }

    /**
     * Returns contact, guardian, and consent details for an enquiry, falling back to a sample ContactDto if unknown.
     * Callers: Dev1 (RecipientApiImpl), Dev3 (Notification/Lead), Dev5 (Flag/Manager console). FR-ENQ-03, FR-ENQ-07.
     */
    @Override
    public ContactDto contact(String refNo) {
        String normalized = requireRefNo(refNo);
        StubRecord record = store.get(normalized);
        return record != null ? record.contact() : fallbackContact();
    }

    /**
     * Searches sample and staff-created enquiries with optional filters (source, programme, entryPath, status) and paging.
     * Callers: Dev5 (manager enquiry list and CSV export). FR-ENQ-06, FR-RTE-06.
     */
    @Override
    public PageResponse<EnquiryDto> search(Map<String, String> filter, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? 20 : size;
        Map<String, String> safeFilter = filter == null ? Map.of() : filter;

        List<EnquiryDto> matched = store.values().stream()
                .map(StubRecord::enquiry)
                .filter(e -> matches(e.source(), safeFilter.get("source")))
                .filter(e -> matches(e.programme(), safeFilter.get("programme")))
                .filter(e -> matches(e.entryPath(), safeFilter.get("entryPath")))
                .filter(e -> matches(e.status(), safeFilter.get("status")))
                .sorted(Comparator.comparing(EnquiryDto::refNo))
                .toList();

        int fromIndex = Math.min(safePage * safeSize, matched.size());
        int toIndex = Math.min(fromIndex + safeSize, matched.size());
        return new PageResponse<>(matched.subList(fromIndex, toIndex), safePage, safeSize, matched.size());
    }

    /**
     * Creates a stub staff-entered enquiry (walk-in, telephone, or event), records an audit entry, and returns its new refNo.
     * Callers: Dev5 (staff enquiry intake). FR-ENQ-06, FR-RTE-09.
     */
    @Override
    public String createByStaff(Map<String, Object> request) {
        Map<String, Object> data = request == null ? Map.of() : request;
        String refNo = "ENQ-" + sequence.incrementAndGet();

        String status = stringOrDefault(data.get("status"), DEFAULT_STATUS);
        String entryPath = stringOrDefault(data.get("entryPath"), DEFAULT_ENTRY_PATH);
        String programme = stringOrDefault(data.get("programme"), DEFAULT_PROGRAMME);
        String source = stringOrDefault(data.get("source"), "WALK_IN");
        String title = stringOrDefault(data.get("title"), "Mr");
        String firstName = stringOrDefault(data.get("firstName"), "Staff");
        String middleName = stringOrNull(data.get("middleName"));
        String lastName = stringOrDefault(data.get("lastName"), "Enquirer");
        String ageGroup = stringOrDefault(data.get("ageGroup"), DEFAULT_AGE_GROUP);
        String helpMessage = stringOrDefault(data.get("helpMessage"), "Staff-entered stub enquiry");

        EnquiryDto enquiry = new EnquiryDto(
                refNo, status, entryPath, programme, source,
                title, firstName, middleName, lastName, ageGroup, helpMessage
        );
        ContactDto contact = new ContactDto(
                stringOrDefault(data.get("email"), "staff.enquirer@example.com"),
                stringOrDefault(data.get("phone"), "+94770000001"),
                stringOrDefault(data.get("preferredContactMethod"), "PHONE"),
                stringOrNull(data.get("guardianName")),
                stringOrNull(data.get("guardianContact")),
                booleanOrDefault(data.get("contactConsent"), true),
                booleanOrDefault(data.get("marketingConsent"), false),
                booleanOrDefault(data.get("guardianConsent"), "UNDER_18".equalsIgnoreCase(ageGroup))
        );

        store.put(refNo, new StubRecord(enquiry, contact));
        auditApi.log("STAFF", "ENQUIRY_CREATED", "ENQUIRY", refNo,
                "Stub staff enquiry created (source=" + source + ")");
        return refNo;
    }

    /**
     * Updates the status of an enquiry in memory (or stores a stub entry if unknown) and records an audit entry.
     * Callers: Dev4 (application updates), Dev5 (rejection / routing). FR-ENQ-09, FR-RTE-08.
     */
    @Override
    public void updateStatus(String refNo, String status) {
        String normalized = requireRefNo(refNo);
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status is required.");
        }

        StubRecord existing = store.get(normalized);
        EnquiryDto base = existing != null ? existing.enquiry() : fallbackEnquiry(normalized);
        ContactDto baseContact = existing != null ? existing.contact() : fallbackContact();

        EnquiryDto updated = new EnquiryDto(
                base.refNo(), status, base.entryPath(), base.programme(), base.source(),
                base.title(), base.firstName(), base.middleName(), base.lastName(),
                base.ageGroup(), base.helpMessage()
        );
        store.put(normalized, new StubRecord(updated, baseContact));
        auditApi.log("SYSTEM", "ENQUIRY_STATUS_CHANGED", "ENQUIRY", normalized,
                "Status changed to " + status);
    }

    /**
     * Returns enquiry counts grouped by source, programme, entryPath, or status from the current in-memory records.
     * Callers: Dev4 (marketing dashboards), Dev5 (manager statistics). FR-ENQ-06, FR-MKT-04.
     */
    @Override
    public Map<String, Long> statistics(String groupBy) {
        String key = (groupBy == null || groupBy.isBlank()) ? "source" : groupBy.trim().toLowerCase();
        return store.values().stream()
                .map(StubRecord::enquiry)
                .collect(Collectors.groupingBy(
                        e -> switch (key) {
                            case "programme" -> nonNullKey(e.programme());
                            case "entrypath", "entry_path" -> nonNullKey(e.entryPath());
                            case "status" -> nonNullKey(e.status());
                            default -> nonNullKey(e.source());
                        },
                        LinkedHashMap::new,
                        Collectors.counting()
                ));
    }

    private void seedSamples() {
        store.put("ENQ-1", new StubRecord(
                new EnquiryDto("ENQ-1", "NEW", "NEED_COUNSELLOR", "BSc Computer Science", "WEB",
                        "Mr", "Kasun", null, "Perera", "18_OR_OVER", "Need guidance on entry requirements"),
                new ContactDto("kasun.perera@example.com", "+94771234567", "EMAIL",
                        null, null, true, true, false)
        ));
        store.put("ENQ-1042", new StubRecord(
                new EnquiryDto("ENQ-1042", "IN_PROGRESS", "KNOW_PROCESS", "BEng Software Engineering", "CAMPAIGN",
                        "Ms", "Nimali", "Dilani", "Silva", "18_OR_OVER", "Ready to apply for September intake"),
                new ContactDto("nimali.silva@example.com", "+94772345678", "PHONE",
                        null, null, true, false, false)
        ));
        store.put("ENQ-1043", new StubRecord(
                new EnquiryDto("ENQ-1043", "NEW", "NEED_COUNSELLOR", "BSc Data Science", "EVENT",
                        "Mr", "Amal", null, "Fernando", "UNDER_18", "Parent requesting fee breakdown"),
                new ContactDto("amal.fernando@example.com", "+94773456789", "EMAIL",
                        "Saman Fernando", "+94779876543", true, true, true)
        ));
    }

    private static EnquiryDto fallbackEnquiry(String refNo) {
        return new EnquiryDto(
                refNo, DEFAULT_STATUS, DEFAULT_ENTRY_PATH, DEFAULT_PROGRAMME, DEFAULT_SOURCE,
                "Mr", "Sample", null, "Applicant", DEFAULT_AGE_GROUP, "Sample Sprint 1 stub enquiry"
        );
    }

    private static ContactDto fallbackContact() {
        return new ContactDto(
                "sample.applicant@example.com", "+94770000000", "EMAIL",
                null, null, true, false, false
        );
    }

    private static String requireRefNo(String refNo) {
        if (refNo == null || refNo.isBlank()) {
            throw new IllegalArgumentException("Enquiry reference number is required.");
        }
        return refNo.trim();
    }

    private static boolean matches(String actual, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        return actual != null && actual.equalsIgnoreCase(expected.trim());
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
