package com.ummm.dev2.enquiry.dto;

/**
 * Confirmation payload returned after submitting an enquiry.
 * Includes the 12-month data deletion notice required by SRS 3.2 (FR-ENQ-01, FR-ENQ-05).
 * Callers: EnquiryController.
 */
public record EnquiryCreateResponse(
        String refNo,
        String status,
        boolean pendingProgrammeMatch,
        String deletionNotice
) {}
