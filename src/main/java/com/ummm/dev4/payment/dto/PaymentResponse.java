package com.ummm.dev4.payment.dto;

import com.ummm.shared.enums.PaymentStatus;

import java.time.Instant;

// The payment of an application as the applicant and staff see it (FR-PAY-07).
// option, reference and paidAt are null until they exist. status is NOT_PAID when nothing was chosen yet.
public record PaymentResponse(
        Long applicationId,
        String refNo,
        String option,
        PaymentStatus status,
        String reference,
        Instant paidAt
) {
}