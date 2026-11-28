package com.ummm.dev5.audit.dto;

import com.ummm.dev5.audit.entity.AuditLog;
import java.time.Instant;

/**
 * One row in the response of GET /audit-logs.
 * A record is a short immutable class: these fields become the JSON fields.
 * FR-ENQ-10.
 */
public record AuditLogDto(
        Long id,
        String actor,
        String action,
        String entityType,
        String refNo,
        String details,
        Instant createdAt) {

    /** Converts an AuditLog entity into this response shape. Called by AuditService.search. */
    public static AuditLogDto from(AuditLog a) {
        return new AuditLogDto(a.getId(), a.getActor(), a.getAction(), a.getEntityType(),
                a.getRefNo(), a.getDetails(), a.getCreatedAt());
    }
}