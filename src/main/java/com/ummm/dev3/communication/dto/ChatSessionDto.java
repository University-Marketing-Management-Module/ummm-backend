package com.ummm.dev3.communication.dto;

import java.time.OffsetDateTime;
import java.util.List;

/** One conversation for staff review (FR-COM-09). */
public record ChatSessionDto(String sessionId, String refNo, String status, String handoverReason,
                             OffsetDateTime startedAt, OffsetDateTime lastMessageAt,
                             List<ChatEntry> messages) {
}
