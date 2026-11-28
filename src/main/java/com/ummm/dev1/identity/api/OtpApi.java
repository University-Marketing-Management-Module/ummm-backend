package com.ummm.dev1.identity.api;

/** Owner: Dev1 (identity). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface OtpApi {
    /** Sends OTP. channel = EMAIL|SMS. */ void send(String channel, String target, String purpose);
    /** Verifies; returns one-time otpToken. */ String verify(String channel, String target, String purpose, String code);
}
