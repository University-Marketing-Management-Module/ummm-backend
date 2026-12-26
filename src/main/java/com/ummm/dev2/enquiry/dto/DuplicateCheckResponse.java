package com.ummm.dev2.enquiry.dto;

/**
 * Response body for POST /api/v1/enquiries/duplicate-check.
 * Indicates exact email+phone match or whether a shared-contact warning/flag applies.
 * Callers: Public enquiry form (via EnquiryController). FR-ENQ-02.
 */
public record DuplicateCheckResponse(
        boolean exactMatch,
        boolean sharedContactDetected,
        String matchedRefNo,
        EnquirySummaryDto existingDetails
) {}
