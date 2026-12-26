package com.ummm.dev2.enquiry.dto;

import java.time.Instant;

/**
 * Public status tracking response (POST /api/v1/enquiries/status) requiring no user account.
 * Callers: EnquiryController, EnquiryStatusService. FR-ENQ-09.
 */
public record EnquiryStatusResponse(
        String refNo,
        String status,
        String entryPath,
        String programme,
        Instant createdAt,
        Instant updatedAt
) {}
