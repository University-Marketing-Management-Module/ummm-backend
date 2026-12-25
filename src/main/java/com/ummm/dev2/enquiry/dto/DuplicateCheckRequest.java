package com.ummm.dev2.enquiry.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for POST /api/v1/enquiries/duplicate-check.
 * Callers: Public enquiry form (via EnquiryController). FR-ENQ-02.
 */
public record DuplicateCheckRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Phone number is required")
        @Size(max = 30)
        String phone
) {}
