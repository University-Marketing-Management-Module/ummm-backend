package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.shared.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Sprint 1 version: no real SMS or email yet and no database record. The accepted code is fixed (ummm.otp.stub-code, default 123456),
 * but the returned otpToken is real: signed, time-limited and tied to channel, target and purpose.
 * Sprint 2: random codes, expiry, attempt limits and resend cooldown (otp_record). Owner: Dev1.
 * Set ummm.otp.stub-enabled=false anywhere that is not a local machine.
 */
@Service
public class OtpApiImpl implements OtpApi {
    private static final Logger log = LoggerFactory.getLogger(OtpApiImpl.class);

    private final JwtService jwt;
    private final boolean stubEnabled;
    private final String stubCode;
    private final long tokenMinutes;

    public OtpApiImpl(JwtService jwt,
                      @Value("${ummm.otp.stub-enabled:true}") boolean stubEnabled,
                      @Value("${ummm.otp.stub-code:123456}") String stubCode,
                      @Value("${ummm.otp.token-minutes:30}") long tokenMinutes) {
        this.jwt = jwt;
        this.stubEnabled = stubEnabled;
        this.stubCode = stubCode;
        this.tokenMinutes = tokenMinutes;
    }

    @Override public void send(String channel, String target, String purpose) {
        log.info("[OTP STUB] would send {} OTP to {} for {}; the stub code is {}", channel, target, purpose, stubCode);
    }

    @Override public String verify(String channel, String target, String purpose, String code) {
        if (!stubEnabled) throw new IllegalStateException("The real OTP service is not available yet");
        if (!stubCode.equals(code)) throw new IllegalArgumentException("Invalid or expired OTP code");
        return jwt.createOtpToken(channel, target, purpose, tokenMinutes);
    }

    @Override public Optional<OtpTokenInfo> validate(String otpToken, String expectedPurpose) {
        if (otpToken == null || otpToken.isBlank()) return Optional.empty();
        try {
            Claims claims = jwt.parse(otpToken);
            if (!"otp".equals(claims.get("tokenUse", String.class))) return Optional.empty();
            String purpose = claims.get("purpose", String.class);
            if (expectedPurpose != null && !expectedPurpose.equals(purpose)) return Optional.empty();
            return Optional.of(new OtpTokenInfo(claims.get("channel", String.class), claims.get("target", String.class), purpose));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}