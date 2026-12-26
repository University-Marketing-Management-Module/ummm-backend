package com.ummm.dev2.enquiry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Public status tracking request (POST /api/v1/enquiries/status) using reference number + OTP token.
 * Callers: EnquiryController. FR-ENQ-09.
 */
public record EnquiryStatusRequest(
        @NotBlank(message = "Enquiry reference number is required")
        @Size(max = 50)
        String refNo,

        @NotBlank(message = "OTP token is required")
        String otpToken
) {}
