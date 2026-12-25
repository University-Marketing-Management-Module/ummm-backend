package com.ummm.dev2.enquiry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for updating an enquiry status (PATCH /api/v1/enquiries/{refNo}/status).
 * Callers: EnquiryController. FR-ENQ-09, FR-RTE-08.
 */
public record UpdateEnquiryStatusRequest(
        @NotBlank(message = "Status is required")
        @Size(max = 30)
        String status
) {}
