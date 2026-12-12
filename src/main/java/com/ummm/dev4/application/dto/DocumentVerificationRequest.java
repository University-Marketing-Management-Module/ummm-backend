package com.ummm.dev4.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Staff decision on one document: status is VERIFIED or UNCLEAR.
public record DocumentVerificationRequest(
        @NotBlank String status,
        @Size(max = 1000) String remarks
) {
}