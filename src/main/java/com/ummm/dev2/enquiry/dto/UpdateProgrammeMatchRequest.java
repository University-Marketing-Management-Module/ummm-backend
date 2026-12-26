package com.ummm.dev2.enquiry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for matching a pending enquiry to a live IIT programme (PATCH /api/v1/enquiries/{refNo}/programme).
 * Callers: EnquiryController. FR-ENQ-08.
 */
public record UpdateProgrammeMatchRequest(
        @NotBlank(message = "Programme ID is required")
        @Size(max = 50)
        String programmeId,

        @NotBlank(message = "Programme name is required")
        @Size(max = 200)
        String programmeName
) {}
