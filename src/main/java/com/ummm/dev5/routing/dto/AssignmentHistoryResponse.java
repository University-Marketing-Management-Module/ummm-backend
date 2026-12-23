package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.entity.AssignmentHistory;
import com.ummm.dev5.routing.enums.AssignmentType;
import java.time.Instant;

/** One line of GET /assignments/{refNo}/history. RTE-14. */
public record AssignmentHistoryResponse(
        Long id,
        String refNo,
        Long oldCounsellorId,     // null for the first assignment
        Long newCounsellorId,
        AssignmentType changeType,
        String changedBy,
        String reason,
        Instant createdAt) {

    /** Converts an entity to its response shape. Called by AssignmentService.history. */
    public static AssignmentHistoryResponse from(AssignmentHistory h) {
        return new AssignmentHistoryResponse(h.getId(), h.getRefNo(), h.getOldCounsellorId(),
                h.getNewCounsellorId(), h.getChangeType(), h.getChangedBy(), h.getReason(), h.getCreatedAt());
    }
}