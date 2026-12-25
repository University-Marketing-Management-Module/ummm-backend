package com.ummm.dev2.enquiry.entity;

import com.ummm.dev2.enquiry.dto.EnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.GuardianRequest;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies entities, DTO Bean Validation (no OTP required yet), and exact V203 SQL alignment.
 * FR-ENQ-01, FR-ENQ-03, FR-ENQ-07, FR-ENQ-08.
 */
class EnquiryModelAndValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void ENQ01_ENQ07_ENQ08_entitiesInitializeFieldsAndTimestamps() {
        Enquiry enquiry = new Enquiry(
                "ENQ-1044", EntryPath.NEED_COUNSELLOR, SourceType.CAMPAIGN,
                "Mr", "Amal", "Perera", "UNDER_18",
                "amal@example.com", "+94771234567", "EMAIL", true
        );
        enquiry.onCreate();
        assertEquals("NEW", enquiry.getStatus());
        assertNotNull(enquiry.getCreatedAt());
        assertNotNull(enquiry.getUpdatedAt());

        EnquiryGuardian guardian = new EnquiryGuardian(
                enquiry, "Saman Perera", "FATHER", "+94779876543", "saman@example.com", true, true);
        assertEquals("FATHER", guardian.getRelationship());
        assertTrue(guardian.isGuardianConsent());

        PendingProgrammeMatch pending = new PendingProgrammeMatch(enquiry, "Computer Science");
        pending.onCreate();
        assertNotNull(pending.getCreatedAt());
        pending.markMatched("CS-BSC");
        assertEquals("CS-BSC", pending.getMatchedProgrammeId());
        assertNotNull(pending.getMatchedAt());
    }

    @Test
    void ENQ01_ENQ03_ENQ04_validEnquiryCreateRequestPassesBeanValidation() {
        EnquiryCreateRequest valid = new EnquiryCreateRequest(
                "Ms", "Nimali", "Dilani", "Silva", "18_OR_OVER",
                SourceType.WEB, "+94772345678", "nimali@example.com",
                "Need fee details", "CS-BSC", "BSc (Hons) Computer Science",
                "September 2027", 2027, "EMAIL", EntryPath.KNOW_PROCESS,
                true, false, "email-otp-token", "phone-otp-token",
                null, null, null, null
        );

        Set<ConstraintViolation<EnquiryCreateRequest>> violations = validator.validate(valid);
        assertTrue(violations.isEmpty(), "Expected no violations, got: " + violations);
    }

    @Test
    void ENQ01_ENQ03_ENQ04_ENQ07_invalidConsentOtpAgeGroupAndGuardianFailValidation() {
        EnquiryCreateRequest invalid = new EnquiryCreateRequest(
                "Mr", "Kasun", null, "Perera", "INVALID_AGE",
                SourceType.WEB, "+94771234567", "not-an-email",
                null, null, null, null, null, "SMS", EntryPath.NEED_COUNSELLOR,
                false, false, "", " ",
                null, null, null,
                new GuardianRequest("", "", "", "bad-email", false, false)
        );

        Set<String> invalidFields = validator.validate(invalid).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());

        assertTrue(invalidFields.contains("ageGroup"));
        assertTrue(invalidFields.contains("email"));
        assertTrue(invalidFields.contains("preferredContactMethod"));
        assertTrue(invalidFields.contains("contactConsent"));
        assertTrue(invalidFields.contains("emailOtpToken"));
        assertTrue(invalidFields.contains("phoneOtpToken"));
        assertTrue(invalidFields.contains("guardian.guardianName"));
        assertTrue(invalidFields.contains("guardian.relationship"));
        assertTrue(invalidFields.contains("guardian.guardianPhone"));
        assertTrue(invalidFields.contains("guardian.guardianEmail"));
    }

    @Test
    void ENQ01_migrationMatchesExactSchemaAndHasNoCrossModuleForeignKeys() throws IOException {
        Path migration = Path.of("src/main/resources/db/migration/dev2/V203__enquiry_tables.sql");
        assertTrue(Files.exists(migration));

        String sql = Files.readString(migration).toLowerCase(Locale.ROOT);
        assertTrue(sql.contains("create sequence enquiry_ref_seq start 1044"));
        assertTrue(sql.contains("create table enquiry "));
        assertTrue(sql.contains("create table enquiry_guardian "));
        assertTrue(sql.contains("create table pending_programme_match "));

        Matcher refMatcher = Pattern.compile("references\\s+([a-z0-9_]+)").matcher(sql);
        while (refMatcher.find()) {
            assertEquals("enquiry", refMatcher.group(1));
        }

        assertAllColumnsPresentInSql(Enquiry.class, sql);
        assertAllColumnsPresentInSql(EnquiryGuardian.class, sql);
        assertAllColumnsPresentInSql(PendingProgrammeMatch.class, sql);
    }

    private static void assertAllColumnsPresentInSql(Class<?> entityClass, String sql) {
        assertNotNull(entityClass.getAnnotation(Table.class));
        for (Field field : entityClass.getDeclaredFields()) {
            Column col = field.getAnnotation(Column.class);
            if (col != null) {
                assertTrue(sql.contains(col.name().toLowerCase(Locale.ROOT)),
                        "Missing column " + col.name() + " for " + entityClass.getSimpleName());
            }
        }
    }
}
