package com.ummm.dev4.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// The applicant chooses to pay in full or by instalments (FR-PAY-05).
public record PaymentOptionRequest(
        @NotBlank @Pattern(regexp = "FULL|INSTALMENT", message = "Option must be FULL or INSTALMENT.") String option
) {
}