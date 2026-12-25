
package com.ummm.dev3.communication.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request for sending a counsellor email to a student.
 * Used by MessageController.
 * Covers FR-COM-03.
 */
public record MessageRequest(

        @NotBlank
        @Size(max = 100)
        String refNo,

        @NotBlank
        @Size(max = 255)
        String subject,

        @NotBlank
        @Size(max = 10000)
        String messageBody

) {
}
