package com.ummm.dev4.application.dto;

import java.time.Instant;

// Defines the response returned after an application is submitted.
public record ApplicationSubmitResponse(
        Long applicationId,
        String refNo,
        String status,
        String documentStatus,
        Instant submittedAt
) {
}