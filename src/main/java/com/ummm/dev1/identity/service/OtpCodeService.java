package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.entity.OtpRecord;
import com.ummm.dev1.identity.repository.OtpRecordRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Generates, stores and checks one-time codes (ENQ-04, FR-ACC-04). Codes are random, stored hashed, expire, lock after too many wrong
 * attempts, work once, and sends are throttled per email or phone. Delivery is not done here. Owner: Dev1.
 */
@Service
public class OtpCodeService {
    /** The plain code exists only here, long enough to send it. It is never stored. */
    public record IssuedCode(Long id, String code, int validMinutes) {}

    private static final String INVALID = "Invalid or expired OTP code";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpRecordRepository records;
    private final PasswordEncoder encoder;
    private final int codeMinutes;
    private final int maxAttempts;
    private final int cooldownSeconds;
    private final int maxPerHour;
    private final Clock clock;

    @Autowired
    public OtpCodeService(OtpRecordRepository records, PasswordEncoder encoder,
                          @Value("${ummm.otp.code-minutes:10}") int codeMinutes,
                          @Value("${ummm.otp.max-attempts:5}") int maxAttempts,
                          @Value("${ummm.otp.resend-cooldown-seconds:60}") int cooldownSeconds,
                          @Value("${ummm.otp.max-sends-per-hour:5}") int maxPerHour) {
        this(records, encoder, codeMinutes, maxAttempts, cooldownSeconds, maxPerHour, Clock.systemUTC());
    }

    public OtpCodeService(OtpRecordRepository records, PasswordEncoder encoder, int codeMinutes, int maxAttempts,
                          int cooldownSeconds, int maxPerHour, Clock clock) {
        this.records = records;
        this.encoder = encoder;
        this.codeMinutes = Math.max(1, codeMinutes);
        this.maxAttempts = Math.max(1, maxAttempts);
        this.cooldownSeconds = Math.max(0, cooldownSeconds);
        this.maxPerHour = Math.max(1, maxPerHour);
        this.clock = clock;
    }

    /** Creates a new code for this target and purpose. Throws 429 when sent too often. Older codes stop working. */
    @Transactional
    public IssuedCode issue(String channel, String target, String purpose) {
        String ch = channel(channel);
        String key = key(ch, target);
        Instant now = clock.instant();

        Optional<OtpRecord> latest = records.findFirstByChannelAndTargetAndPurposeOrderByCreatedAtDescIdDesc(ch, key, purpose)
                .filter(r -> !OtpRecord.CANCELLED.equals(r.getStatus()));
        if (latest.isPresent() && latest.get().getCreatedAt().plusSeconds(cooldownSeconds).isAfter(now)) {
            throw tooMany("Please wait a moment before requesting another code");
        }
        long lastHour = records.countByChannelAndTargetAndCreatedAtAfterAndStatusNot(ch, key, now.minus(Duration.ofHours(1)), OtpRecord.CANCELLED);
        if (lastHour >= maxPerHour) {
            throw tooMany("Too many codes were requested. Please try again later");
        }

        for (OtpRecord old : records.lockPending(ch, key, purpose)) old.setStatus(OtpRecord.SUPERSEDED);

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        OtpRecord record = new OtpRecord();
        record.setChannel(ch);
        record.setTarget(key);
        record.setPurpose(purpose);
        record.setCodeHash(encoder.encode(code));
        record.setCreatedAt(now);
        record.setExpiresAt(now.plus(Duration.ofMinutes(codeMinutes)));
        OtpRecord saved = records.save(record);

        records.deleteByCreatedAtBefore(now.minus(Duration.ofDays(1)));
        return new IssuedCode(saved.getId(), code, codeMinutes);
    }

    /**
     * Checks a code. Returns normally only when it is right, unexpired and unused, and then marks it used.
     * Every failure is the same IllegalArgumentException. Wrong attempts are counted even though the call fails.
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void verify(String channel, String target, String purpose, String code) {
        String ch = channel(channel);
        String key = key(ch, target);
        Instant now = clock.instant();

        List<OtpRecord> pending = records.lockPending(ch, key, purpose);
        if (pending.isEmpty()) throw new IllegalArgumentException(INVALID);
        OtpRecord record = pending.get(0);

        if (!record.getExpiresAt().isAfter(now)) {
            record.setStatus(OtpRecord.EXPIRED);
            records.save(record);
            throw new IllegalArgumentException(INVALID);
        }
        record.setAttempts(record.getAttempts() + 1);
        boolean right = code != null && !code.isBlank() && encoder.matches(code, record.getCodeHash());
        if (!right) {
            if (record.getAttempts() >= maxAttempts) record.setStatus(OtpRecord.LOCKED);
            records.save(record);
            throw new IllegalArgumentException(INVALID);
        }
        record.setStatus(OtpRecord.VERIFIED);
        records.save(record);
    }

    /** Call when the message could not be delivered, so the person is not stuck in the resend cooldown. */
    @Transactional
    public void cancel(Long id) {
        records.findById(id).filter(r -> OtpRecord.PENDING.equals(r.getStatus())).ifPresent(r -> {
            r.setStatus(OtpRecord.CANCELLED);
            records.save(r);
        });
    }

    private static String channel(String channel) {
        if (channel == null || channel.isBlank()) throw new IllegalArgumentException("A channel is required");
        return channel.trim().toUpperCase();
    }

    /** Lower-case email, or the last 9 digits of a phone number, so different spellings of one contact share limits. */
    static String key(String channel, String target) {
        String t = target == null ? "" : target.trim();
        String key;
        if ("SMS".equals(channel)) {
            String digits = t.replaceAll("\\D", "");
            key = digits.length() > 9 ? digits.substring(digits.length() - 9) : digits;
        } else {
            key = t.toLowerCase();
        }
        if (key.isEmpty() || key.length() > 255) throw new IllegalArgumentException("A valid target is required");
        return key;
    }

    private static ResponseStatusException tooMany(String message) {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}