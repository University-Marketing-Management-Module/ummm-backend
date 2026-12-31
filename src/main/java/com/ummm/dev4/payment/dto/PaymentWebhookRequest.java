package com.ummm.dev4.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// What the payment provider sends when a payment ends. result is PAID or FAILED.
public record PaymentWebhookRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 100) String reference,
        @NotBlank @Pattern(regexp = "PAID|FAILED", message = "Result must be PAID or FAILED.") String result
) {
}