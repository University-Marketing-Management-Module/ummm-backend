package com.ummm.dev4.payment.api;

/** Owner: Dev4 (payment). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface PaymentApi {
    com.ummm.shared.enums.PaymentStatus status(Long applicationId);
}
