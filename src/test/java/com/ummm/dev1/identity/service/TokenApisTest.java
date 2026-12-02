package com.ummm.dev1.identity.service;

import static org.junit.jupiter.api.Assertions.*;

import com.ummm.dev1.identity.api.LinkTokenApi;
import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.shared.security.JwtService;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for the OTP and link token contracts. No database needed. */
class TokenApisTest {
    private final JwtService jwt = new JwtService("test-secret-test-secret-test-secret-1234", 60, 7);
    private final OtpApiImpl otp = new OtpApiImpl(jwt, true, "123456", 30);
    private final LinkTokenApiImpl links = new LinkTokenApiImpl(jwt, 7);

    @Test void validOtpTokenReturnsItsDetails() {
        String token = otp.verify("EMAIL", "a@b.lk", TokenPurposes.START_APPLICATION, "123456");
        var info = otp.validate(token, TokenPurposes.START_APPLICATION).orElseThrow();
        assertEquals("EMAIL", info.channel());
        assertEquals("a@b.lk", info.target());
        assertEquals(TokenPurposes.START_APPLICATION, info.purpose());
    }

    @Test void wrongCodeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", "a@b.lk", "X", "000000"));
    }

    @Test void otpTokenForAnotherPurposeIsRejected() {
        String token = otp.verify("SMS", "0771234567", TokenPurposes.ENQUIRY_SUBMIT, "123456");
        assertTrue(otp.validate(token, TokenPurposes.START_APPLICATION).isEmpty());
    }

    @Test void garbageAndBlankTokensAreRejected() {
        assertTrue(otp.validate("not-a-token", null).isEmpty());
        assertTrue(otp.validate("", null).isEmpty());
        assertTrue(otp.validate(null, null).isEmpty());
    }

    @Test void aLoginTokenIsNotAnOtpToken() {
        String access = jwt.createAccessToken(1L, "x@y.lk", "STAFF", List.of("ADMIN"), List.of("ROLE_MANAGE"));
        assertTrue(otp.validate(access, null).isEmpty());
    }

    @Test void expiredOtpTokenIsRejected() {
        String expired = jwt.createOtpToken("EMAIL", "a@b.lk", TokenPurposes.START_APPLICATION, -1);
        assertTrue(otp.validate(expired, TokenPurposes.START_APPLICATION).isEmpty());
    }

    @Test void linkTokenRoundTrip() {
        String token = links.issue("ENQ-1042", TokenPurposes.APPLICATION_LINK);
        var info = links.validate(token, TokenPurposes.APPLICATION_LINK).orElseThrow();
        assertEquals("ENQ-1042", info.refNo());
    }

    @Test void linkAndOtpTokensAreNotInterchangeable() {
        String link = links.issue("ENQ-1", TokenPurposes.APPLICATION_LINK);
        String otpToken = otp.verify("EMAIL", "a@b.lk", TokenPurposes.APPLICATION_LINK, "123456");
        assertTrue(otp.validate(link, null).isEmpty());
        assertTrue(links.validate(otpToken, null).isEmpty());
    }
}