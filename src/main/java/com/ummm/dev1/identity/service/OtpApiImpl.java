package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.OtpApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** STUB: logs the request and accepts any code. Real OTP (expiry, attempts, cooldown) comes in Sprint 2. Owner: Dev1. */
@Service
public class OtpApiImpl implements OtpApi {
    private static final Logger log = LoggerFactory.getLogger(OtpApiImpl.class);

    @Override public void send(String channel, String target, String purpose) {
        log.info("[OTP STUB] would send {} OTP to {} for {}", channel, target, purpose);
    }

    @Override public String verify(String channel, String target, String purpose, String code) {
        return "stub-otp-token";
    }
}