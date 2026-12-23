package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.entity.Assignment;
import com.ummm.dev5.routing.enums.AssignmentType;
import java.time.Instant;

/** Current assignment of one enquiry. Returned by PUT /assignments/{refNo}. RTE-03. */
public record AssignmentResponse(
        String refNo,
        Long counsellorId,
        Long groupId,
        AssignmentType assignmentType,   // AUTOMATIC or MANUAL
        String assignedBy,               // staff username, or "system"
        Instant updatedAt) {

    /** Converts the entity to the response shape. Called by AssignmentService.reassign. */
    public static AssignmentResponse from(Assignment a) {
        return new AssignmentResponse(a.getRefNo(), a.getCounsellorId(), a.getGroupId(),
                a.getAssignmentType(), a.getAssignedBy(), a.getUpdatedAt());
    }
}