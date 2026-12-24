package com.ummm.dev1.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.ummm.dev1.identity.entity.OtpRecord;
import com.ummm.dev1.identity.repository.OtpRecordRepository;
import com.ummm.dev1.identity.service.OtpCodeService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** OTP rules against the real database with a controllable clock. Needs PostgreSQL running. Each test rolls back. Owner: Dev1. */
@SpringBootTest
@Transactional
class OtpCodeServiceIntegrationTest {
    private static final String PURPOSE = "START_APPLICATION";

    static class TestClock extends Clock {
        private Instant now = Instant.parse("2027-01-01T10:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Autowired OtpRecordRepository records;
    @Autowired PasswordEncoder encoder;
    private TestClock clock;
    private OtpCodeService otp;

    @BeforeEach void setUp() {
        clock = new TestClock();
        otp = new OtpCodeService(records, encoder, 10, 5, 60, 5, clock);
    }

    private String email() { return "otp-" + UUID.randomUUID().toString().substring(0, 8) + "@ummm.test"; }

    private String wrongCode(String actual) { return "000000".equals(actual) ? "111111" : "000000"; }

    @Test void aValidCodeWorksOnlyOnce() {
        String to = email();
        var issued = otp.issue("EMAIL", to, PURPOSE);
        otp.verify("EMAIL", to, PURPOSE, issued.code());
        assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", to, PURPOSE, issued.code()));
    }

    @Test void theCodeIsSixDigitsAndStoredHashed() {
        var issued = otp.issue("EMAIL", email(), PURPOSE);
        assertTrue(issued.code().matches("\\d{6}"));
        OtpRecord stored = records.findById(issued.id()).orElseThrow();
        assertNotEquals(issued.code(), stored.getCodeHash());
        assertTrue(encoder.matches(issued.code(), stored.getCodeHash()));
    }

    @Test void fewWrongAttemptsDoNotBlockTheRightCode() {
        String to = email();
        var issued = otp.issue("EMAIL", to, PURPOSE);
        for (int i = 0; i < 4; i++) {
            assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", to, PURPOSE, wrongCode(issued.code())));
        }
        otp.verify("EMAIL", to, PURPOSE, issued.code());
    }

    @Test void fiveWrongAttemptsLockTheCode() {
        String to = email();
        var issued = otp.issue("EMAIL", to, PURPOSE);
        for (int i = 0; i < 5; i++) {
            assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", to, PURPOSE, wrongCode(issued.code())));
        }
        assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", to, PURPOSE, issued.code()));
    }

    @Test void anExpiredCodeIsRejected() {
        String to = email();
        var issued = otp.issue("EMAIL", to, PURPOSE);
        clock.advance(Duration.ofMinutes(10).plusSeconds(1));
        assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", to, PURPOSE, issued.code()));
    }

    @Test void aCodeThatWasNeverIssuedIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", email(), PURPOSE, "123456"));
    }

    @Test void sendingAgainTooSoonIsTooManyRequests() {
        String to = email();
        otp.issue("EMAIL", to, PURPOSE);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> otp.issue("EMAIL", to, PURPOSE));
        assertEquals(429, ex.getStatusCode().value());
        clock.advance(Duration.ofSeconds(61));
        otp.issue("EMAIL", to, PURPOSE);
    }

    @Test void aNewCodeReplacesTheOldOne() {
        String to = email();
        var first = otp.issue("EMAIL", to, PURPOSE);
        clock.advance(Duration.ofSeconds(61));
        var second = otp.issue("EMAIL", to, PURPOSE);
        assumeFalse(first.code().equals(second.code()));
        assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", to, PURPOSE, first.code()));
        otp.verify("EMAIL", to, PURPOSE, second.code());
    }

    @Test void sendsAreCappedPerHour() {
        String to = email();
        for (int i = 0; i < 5; i++) {
            otp.issue("EMAIL", to, PURPOSE);
            clock.advance(Duration.ofSeconds(61));
        }
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> otp.issue("EMAIL", to, PURPOSE));
        assertEquals(429, ex.getStatusCode().value());
        clock.advance(Duration.ofHours(1));
        otp.issue("EMAIL", to, PURPOSE);
    }

    @Test void aCodeOnlyWorksForItsOwnPurpose() {
        String to = email();
        var issued = otp.issue("EMAIL", to, PURPOSE);
        assertThrows(IllegalArgumentException.class, () -> otp.verify("EMAIL", to, "PASSWORD_RESET", issued.code()));
    }

    @Test void differentWaysToWriteAPhoneNumberAreTheSamePhone() {
        var issued = otp.issue("SMS", "+94771234567", PURPOSE);
        otp.verify("SMS", "077 123 4567", PURPOSE, issued.code());
    }

    @Test void aCancelledSendDoesNotStartTheCooldown() {
        String to = email();
        var issued = otp.issue("EMAIL", to, PURPOSE);
        otp.cancel(issued.id());
        otp.issue("EMAIL", to, PURPOSE);
    }
}