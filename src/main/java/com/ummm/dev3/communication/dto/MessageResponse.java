
package com.ummm.dev3.communication.dto;

import java.time.OffsetDateTime;

/**
 * Response containing counsellor message delivery information.
 * Used by MessageService and MessageController.
 * Covers FR-COM-03.
 */
public record MessageResponse(
        Long id,
        String messageId,
        String recipient,
        String subject,
        String channel,
        String status,
        String errorMessage,
        OffsetDateTime createdAt,
        OffsetDateTime sentAt
) {
}
