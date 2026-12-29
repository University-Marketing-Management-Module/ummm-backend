package com.ummm.dev3.communication.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Visitor message; refNo is optional. */
public record ChatMessageRequest(@NotBlank @Size(max = 500) String message,
                                 @Size(max = 40) String refNo) {
}
