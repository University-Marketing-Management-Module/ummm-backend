package com.ummm.dev4.application.dto;

import java.time.Instant;

// One line of the staff application list (GET /applications).
// programme is the course id the applicant chose (or null). submittedAt is null for a draft.
public record ApplicationListItem(
        Long id,
        String refNo,
        String status,
        String documentStatus,
        String programme,
        Instant createdAt,
        Instant submittedAt
) {
}