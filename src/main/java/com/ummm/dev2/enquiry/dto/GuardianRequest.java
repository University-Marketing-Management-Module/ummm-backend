package com.ummm.dev2.enquiry.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Guardian details and consent payload for UNDER_18 or parent-submitted enquiries.
 * Callers: EnquiryCreateRequest, StaffEnquiryCreateRequest. FR-ENQ-07.
 */
public record GuardianRequest(
        @NotBlank(message = "Guardian name is required")
        @Size(max = 200)
        String guardianName,

        @NotBlank(message = "Guardian relationship is required")
        @Size(max = 30)
        String relationship,

        @NotBlank(message = "Guardian phone is required")
        @Size(max = 30)
        String guardianPhone,

        @Email(message = "Guardian email must be valid")
        @Size(max = 254)
        String guardianEmail,

        boolean guardianConsent,
        boolean submittedByParent
) {}
