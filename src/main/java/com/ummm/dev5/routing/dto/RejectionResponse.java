package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.entity.Rejection;
import com.ummm.dev5.routing.enums.RejectionEntityType;
import java.time.Instant;

/** A saved rejection, as returned by the API. */
public record RejectionResponse(Long id, RejectionEntityType entityType, String refNo,
                                String reason, String rejectedBy, Instant createdAt) {

    /** Converts the database entity into the response. */
    public static RejectionResponse from(Rejection r) {
        return new RejectionResponse(r.getId(), r.getEntityType(), r.getRefNo(),
                r.getReason(), r.getRejectedBy(), r.getCreatedAt());
    }
}