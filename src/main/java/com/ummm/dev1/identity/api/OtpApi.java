package com.ummm.dev1.identity.api;

import java.util.Optional;

/** Owner: Dev1 (identity). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. */
public interface OtpApi {
    /** What a valid otpToken proves: this channel and target passed an OTP check for this purpose. */
    record OtpTokenInfo(String channel, String target, String purpose) {}

    /** Sends OTP. channel = EMAIL|SMS. */ void send(String channel, String target, String purpose);

    /** Verifies the code; returns a signed one-time otpToken. Throws IllegalArgumentException for a wrong code. */
    String verify(String channel, String target, String purpose, String code);

    /**
     * Checks an otpToken that was issued earlier by verify().
     * Returns empty if the token is invalid, expired, not an OTP token, or issued for another purpose.
     * expectedPurpose may be null to accept any purpose (see TokenPurposes).
     */
    Optional<OtpTokenInfo> validate(String otpToken, String expectedPurpose);
}