package com.ummm.dev2.enquiry.dto;

import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for public enquiry submission (POST /api/v1/enquiries), matching frontend types.ts.
 * OTP token fields are accepted as optional until OTP checking is wired in a later step.
 * Callers: EnquiryController. FR-ENQ-01 to FR-ENQ-08, FR-PORT-03.
 */
public record EnquiryCreateRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 10)
        String title,

        @NotBlank(message = "First name is required")
        @Size(max = 100)
        String firstName,

        @Size(max = 100)
        String middleName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100)
        String lastName,

        @NotBlank(message = "Age group is required")
        @Pattern(regexp = "18_OR_OVER|UNDER_18", message = "ageGroup must be 18_OR_OVER or UNDER_18")
        String ageGroup,

        @NotNull(message = "Source is required")
        SourceType source,

        @NotBlank(message = "Phone number is required")
        @Size(max = 30)
        String phone,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 254)
        String email,

        @Size(max = 2000)
        String helpMessage,

        @Size(max = 100)
        String programmeId,

        @Size(max = 255)
        String programme,

        @Size(max = 100)
        String intake,

        Integer intakeYear,

        @NotBlank(message = "Preferred contact method is required")
        @Pattern(regexp = "EMAIL|PHONE", message = "preferredContactMethod must be EMAIL or PHONE")
        String preferredContactMethod,

        @NotNull(message = "Entry path is required")
        EntryPath entryPath,

        @AssertTrue(message = "Contact consent is required")
        boolean contactConsent,

        boolean marketingConsent,

        @NotBlank(message = "Email OTP token is required")
        String emailOtpToken,

        @NotBlank(message = "Phone OTP token is required")
        String phoneOtpToken,

        @Size(max = 100)
        String campaignId,

        Long eventId,

        @Size(max = 20)
        String duplicateOfRefNo,

        @Valid
        GuardianRequest guardian
) {}
