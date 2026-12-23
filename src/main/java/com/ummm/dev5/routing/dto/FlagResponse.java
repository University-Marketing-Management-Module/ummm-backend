package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.entity.EnquiryFlag;
import com.ummm.dev5.routing.enums.FlagStatus;
import java.time.Instant;

/** One shared-contact flag as shown on the review screen. Returned by GET /flags and PATCH /flags/{id}. ENQ-11. */
public record FlagResponse(
        Long id,
        String refNo,           // the enquiry that raised the flag
        String otherRefNo,      // the enquiry it shares contact details with
        String reason,          // why Dev2 raised it, e.g. "same phone"
        FlagStatus status,      // OPEN, KEPT_SEPARATE or LINKED
        String reviewedBy,      // staff username, null while OPEN
        Instant reviewedAt,     // null while OPEN
        Instant createdAt) {

    /** Converts the entity to the response shape. */
    public static FlagResponse from(EnquiryFlag f) {
        return new FlagResponse(f.getId(), f.getRefNo(), f.getOtherRefNo(), f.getReason(), f.getStatus(),
                f.getReviewedBy(), f.getReviewedAt(), f.getCreatedAt());
    }
}