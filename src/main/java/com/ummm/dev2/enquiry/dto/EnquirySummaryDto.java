package com.ummm.dev2.enquiry.dto;

/**
 * Public/staff summary projection of an enquiry (no restricted identity/academic fields).
 * Callers: DuplicateCheckResponse, EnquiryController. FR-ENQ-01, FR-ENQ-02.
 */
public record EnquirySummaryDto(
        String refNo,
        String status,
        String entryPath,
        String programmeId,
        String programme,
        String source,
        String title,
        String firstName,
        String middleName,
        String lastName,
        String ageGroup,
        String helpMessage
) {}
