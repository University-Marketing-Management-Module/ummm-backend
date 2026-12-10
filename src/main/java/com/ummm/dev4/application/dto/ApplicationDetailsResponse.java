package com.ummm.dev4.application.dto;

import java.util.List;

// An application with its personal and course details.
public record ApplicationDetailsResponse(
        Long applicationId,
        String refNo,
        String status,
        String documentStatus,
        String address,
        String country,
        String branch,
        String programme,
        String intake,
        String studyMode,
        boolean detailsLocked,
        List<String> missingDetails
) {
}