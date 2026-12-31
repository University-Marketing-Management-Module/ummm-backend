package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.dto.GuardianRequest;
import com.ummm.dev2.enquiry.dto.StaffEnquiryCreateRequest;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import com.ummm.dev2.enquiry.repository.EnquiryGuardianRepository;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import com.ummm.shared.response.PageResponse;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Database-backed implementation of {@link EnquiryApi}.
 * Executes search and statistics directly in PostgreSQL, enforces strict validation on {@code createByStaff},
 * and restricts {@code updateStatus} to agreed enquiry status codes.
 * Callers: Dev1, Dev3, Dev4, Dev5, and EnquiryController. FR-ENQ-01 to FR-ENQ-10.
 */
@Service
public class EnquiryApiImpl implements EnquiryApi {

    public static final Set<String> ALLOWED_STATUSES = Set.of(
            "NEW",
            "ASSIGNED",
            "IN_PROGRESS",
            "PENDING_PROGRAMME_MATCH",
            "APPLIED",
            "REJECTED"
    );

    private static final Set<String> ALLOWED_AGE_GROUPS = Set.of("18_OR_OVER", "UNDER_18");
    private static final Set<String> ALLOWED_CONTACT_METHODS = Set.of("EMAIL", "PHONE");

    private final EnquiryRepository enquiryRepository;
    private final EnquiryGuardianRepository guardianRepository;
    private final EnquiryService enquiryService;
    private final AuditApi auditApi;

    /**
     * Constructs the database-backed EnquiryApi implementation.
     * Callers: Spring dependency injection and unit tests. FR-ENQ-01.
     */
    public EnquiryApiImpl(
            EnquiryRepository enquiryRepository,
            EnquiryGuardianRepository guardianRepository,
            EnquiryService enquiryService,
            AuditApi auditApi) {
        this.enquiryRepository = enquiryRepository;
        this.guardianRepository = guardianRepository;
        this.enquiryService = enquiryService;
        this.auditApi = auditApi;
    }

    /**
     * Returns one enquiry by reference number from PostgreSQL, or 404 if not found.
     * Callers: Dev3 (lead details), Dev4 (application prefill), Dev5 (manager view). FR-ENQ-01, FR-ENQ-06.
     */
    @Override
    @Transactional(readOnly = true)
    public EnquiryDto get(String refNo) {
        return toDto(findOrThrow(refNo));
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
     * Searches stored enquiries in PostgreSQL using JPA Specification + Pageable (no in-memory findAll).
     * Filters: source, programme, entryPath, status, year, intake.
     * Callers: Dev5 (manager enquiry list and CSV export), EnquiryController. FR-ENQ-06, FR-RTE-06.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<EnquiryDto> search(Map<String, String> filter, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? 20 : size;
        Map<String, String> safeFilter = filter == null ? Map.of() : filter;

        Specification<Enquiry> spec = buildSearchSpec(safeFilter);
        Page<Enquiry> result = enquiryRepository.findAll(
                spec, PageRequest.of(safePage, safeSize, Sort.by("refNo").ascending()));

        return new PageResponse<>(
                result.getContent().stream().map(EnquiryApiImpl::toDto).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
    }

    /**
     * Strictly validates required staff-enquiry fields (no fake default values) and delegates to {@link EnquiryService#createStaffEnquiry}
     * so guardian, consent, programme, assignment, event, and audit rules all apply.
     * Callers: cross-module callers via {@link EnquiryApi}. FR-ENQ-06, FR-RTE-09.
     */
    @Override
    @Transactional
    public String createByStaff(Map<String, Object> request) {
        if (request == null || request.isEmpty()) {
            throw new IllegalArgumentException("Staff enquiry request payload is required.");
        }

        String title = requireField(request, "title");
        String firstName = requireField(request, "firstName");
        String middleName = stringOrNull(request.get("middleName"));
        String lastName = requireField(request, "lastName");
        String ageGroup = requireField(request, "ageGroup").toUpperCase(Locale.ROOT);
        if (!ALLOWED_AGE_GROUPS.contains(ageGroup)) {
            throw new IllegalArgumentException("ageGroup must be 18_OR_OVER or UNDER_18.");
        }

        SourceType source = parseRequiredEnum(SourceType.class, requireField(request, "source"), "source");
        EntryPath entryPath = parseRequiredEnum(EntryPath.class, requireField(request, "entryPath"), "entryPath");

        String phone = requireField(request, "phone");
        String email = requireField(request, "email");
        if (!email.contains("@")) {
            throw new IllegalArgumentException("Valid email is required.");
        }

        String preferredContactMethod = requireField(request, "preferredContactMethod").toUpperCase(Locale.ROOT);
        if (!ALLOWED_CONTACT_METHODS.contains(preferredContactMethod)) {
            throw new IllegalArgumentException("preferredContactMethod must be EMAIL or PHONE.");
        }

        boolean contactConsent = parseRequiredBoolean(request, "contactConsent");
        boolean marketingConsent = booleanOrDefault(request.get("marketingConsent"), false);

        GuardianRequest guardian = extractGuardian(request);
        Integer intakeYear = parseOptionalInt(request.get("intakeYear"), "intakeYear");
        Long eventId = parseOptionalLong(request.get("eventId"), "eventId");
        String actor = stringOrNull(request.get("actor")) != null ? stringOrNull(request.get("actor")) : "STAFF";

        StaffEnquiryCreateRequest typed = new StaffEnquiryCreateRequest(
                title,
                firstName,
                middleName,
                lastName,
                ageGroup,
                source,
                phone,
                email,
                stringOrNull(request.get("helpMessage")),
                stringOrNull(request.get("programmeId")),
                stringOrNull(request.get("programme")),
                stringOrNull(request.get("intake")),
                intakeYear,
                preferredContactMethod,
                entryPath,
                contactConsent,
                marketingConsent,
                stringOrNull(request.get("campaignId")),
                eventId,
                guardian
        );

        EnquiryCreateResponse created = enquiryService.createStaffEnquiry(typed, actor);
        return created.refNo();
    }

    /**
     * Updates the status of a stored enquiry after validating that {@code status} is one of {@link #ALLOWED_STATUSES}.
     * Callers: Dev4 (application updates), Dev5 (rejection / routing), EnquiryController. FR-ENQ-09, FR-RTE-08.
     */
    @Override
    @Transactional
    public void updateStatus(String refNo, String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status is required.");
        }
        String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Unknown enquiry status: " + status
                    + ". Allowed values: " + ALLOWED_STATUSES);
        }

        Enquiry enquiry = findOrThrow(refNo);
        enquiry.setStatus(normalizedStatus);
        enquiryRepository.save(enquiry);

        auditApi.log("SYSTEM", "ENQUIRY_STATUS_CHANGED", "ENQUIRY", enquiry.getRefNo(),
                "Status changed to " + normalizedStatus);
    }

    /**
     * Returns enquiry counts grouped in PostgreSQL via SQL GROUP BY (no in-memory findAll).
     * Callers: Dev4 (marketing dashboards), Dev5 (manager statistics), EnquiryController. FR-ENQ-06, FR-MKT-04.
     */
    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> statistics(String groupBy) {
        String key = (groupBy == null || groupBy.isBlank()) ? "source" : groupBy.trim().toLowerCase(Locale.ROOT);
        List<Object[]> rows = switch (key) {
            case "programme" -> enquiryRepository.countByProgramme();
            case "entrypath", "entry_path" -> enquiryRepository.countByEntryPath();
            case "status" -> enquiryRepository.countByStatus();
            case "campaign", "campaignid", "campaign_id" -> enquiryRepository.countByCampaignId();
            case "event", "eventid", "event_id" -> enquiryRepository.countByEventId();
            default -> enquiryRepository.countBySource();
        };

        Map<String, Long> counts = new LinkedHashMap<>();
        for (Object[] row : rows) {
            String bucket = (row[0] == null || row[0].toString().isBlank()) ? "UNKNOWN" : row[0].toString();
            long count = row[1] instanceof Number n ? n.longValue() : 0L;
            counts.put(bucket, count);
        }
        return counts;
    }

    private static Specification<Enquiry> buildSearchSpec(Map<String, String> filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            String source = trimToNull(filter.get("source"));
            if (source != null) {
                try {
                    predicates.add(cb.equal(root.get("source"), SourceType.valueOf(source.toUpperCase(Locale.ROOT))));
                } catch (IllegalArgumentException ex) {
                    return cb.disjunction();
                }
            }

            String entryPath = trimToNull(filter.get("entryPath"));
            if (entryPath != null) {
                try {
                    predicates.add(cb.equal(root.get("entryPath"), EntryPath.valueOf(entryPath.toUpperCase(Locale.ROOT))));
                } catch (IllegalArgumentException ex) {
                    return cb.disjunction();
                }
            }

            String programme = trimToNull(filter.get("programme"));
            if (programme != null) {
                predicates.add(cb.equal(cb.lower(root.get("programme")), programme.toLowerCase(Locale.ROOT)));
            }

            String status = trimToNull(filter.get("status"));
            if (status != null) {
                predicates.add(cb.equal(cb.upper(root.get("status")), status.toUpperCase(Locale.ROOT)));
            }

            String intake = trimToNull(filter.get("intake"));
            if (intake != null) {
                predicates.add(cb.equal(cb.lower(root.get("intake")), intake.toLowerCase(Locale.ROOT)));
            }

            String year = trimToNull(filter.get("year"));
            if (year != null) {
                try {
                    predicates.add(cb.equal(root.get("intakeYear"), Integer.parseInt(year)));
                } catch (NumberFormatException ex) {
                    return cb.disjunction();
                }
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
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

    @SuppressWarnings("unchecked")
    private static GuardianRequest extractGuardian(Map<String, Object> request) {
        Object nested = request.get("guardian");
        if (nested instanceof Map<?, ?> rawMap) {
            Map<String, Object> g = (Map<String, Object>) rawMap;
            return new GuardianRequest(
                    requireField(g, "guardianName"),
                    requireField(g, "relationship"),
                    requireField(g, "guardianPhone"),
                    stringOrNull(g.get("guardianEmail")),
                    booleanOrDefault(g.get("guardianConsent"), false),
                    booleanOrDefault(g.get("submittedByParent"), false)
            );
        }
        if (stringOrNull(request.get("guardianName")) != null) {
            return new GuardianRequest(
                    requireField(request, "guardianName"),
                    requireField(request, "relationship"),
                    requireField(request, "guardianPhone"),
                    stringOrNull(request.get("guardianEmail")),
                    booleanOrDefault(request.get("guardianConsent"), false),
                    booleanOrDefault(request.get("submittedByParent"), false)
            );
        }
        return null;
    }

    private static String requireField(Map<String, Object> map, String key) {
        String value = stringOrNull(map.get(key));
        if (value == null) {
            throw new IllegalArgumentException("Missing required field: " + key);
        }
        return value;
    }

    private static <E extends Enum<E>> E parseRequiredEnum(Class<E> enumType, String raw, String fieldName) {
        try {
            return Enum.valueOf(enumType, raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid " + fieldName + ": " + raw);
        }
    }

    private static boolean parseRequiredBoolean(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            throw new IllegalArgumentException("Missing required field: " + key);
        }
        if (val instanceof Boolean b) {
            return b;
        }
        String str = val.toString().trim();
        if ("true".equalsIgnoreCase(str)) return true;
        if ("false".equalsIgnoreCase(str)) return false;
        throw new IllegalArgumentException("Invalid boolean value for " + key);
    }

    private static Integer parseOptionalInt(Object value, String fieldName) {
        if (value == null) return null;
        if (value instanceof Number n) return n.intValue();
        String str = stringOrNull(value);
        if (str == null) return null;
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid integer for " + fieldName + ": " + str);
        }
    }

    private static Long parseOptionalLong(Object value, String fieldName) {
        if (value == null) return null;
        if (value instanceof Number n) return n.longValue();
        String str = stringOrNull(value);
        if (str == null) return null;
        try {
            return Long.parseLong(str);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid number for " + fieldName + ": " + str);
        }
    }

    private static String stringOrNull(Object value) {
        if (value == null) {
            return null;
        }
        String str = value.toString().trim();
        return str.isEmpty() ? null : str;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String str = value.trim();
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
}
