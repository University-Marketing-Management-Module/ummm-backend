package com.ummm.dev2.enquiry.dto;

/**
 * Response body for POST /api/v1/enquiries/duplicate-check.
 * When exactMatch is true without valid OTP proof, otpRequired is true and matchedRefNo/existingDetails are omitted.
 * Callers: Public enquiry form (via EnquiryController). FR-ENQ-02.
 */
public record DuplicateCheckResponse(
        boolean exactMatch,
        boolean sharedContactDetected,
        boolean otpRequired,
        String matchedRefNo,
        EnquirySummaryDto existingDetails
) {}
