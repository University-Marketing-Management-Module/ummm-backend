package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.shared.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * One-time codes (ENQ-04, FR-ACC-04). Two modes:
 * - ummm.otp.stub-enabled=true (local default): the accepted code is fixed (ummm.otp.stub-code) and nothing is sent.
 * - ummm.otp.stub-enabled=false: random codes are stored hashed (OtpCodeService) and delivered through NotificationApi.
 * In both modes the returned otpToken is signed, time-limited and tied to channel, target and purpose.
 * Never turn the stub off until the OTP templates are in the communication module. Owner: Dev1.
 */
@Service
public class OtpApiImpl implements OtpApi {
    private static final Logger log = LoggerFactory.getLogger(OtpApiImpl.class);

    static final String DEFAULT_EMAIL_TEMPLATE = "otp-verification-email.txt";
    static final String DEFAULT_SMS_TEMPLATE = "otp-verification-sms.txt";
    private static final String INVALID = "Invalid or expired OTP code";
    private static final String DEFAULT_PURPOSE_TEXT = "verify your contact details";
    private static final Map<String, String> PURPOSE_TEXT = Map.of(
            TokenPurposes.ENQUIRY_SUBMIT, "submit your enquiry",
            TokenPurposes.ENQUIRY_STATUS, "check your enquiry status",
            TokenPurposes.START_APPLICATION, "start your application",
            TokenPurposes.PASSWORD_RESET, "reset your password",
            TokenPurposes.CHANGE_PASSWORD, "change your password");

    private final JwtService jwt;
    private final OtpCodeService codes;
    private final NotificationApi notifications;
    private final boolean stubEnabled;
    private final String stubCode;
    private final long tokenMinutes;
    private final String emailTemplate;
    private final String smsTemplate;

    @Autowired
    public OtpApiImpl(JwtService jwt, OtpCodeService codes, NotificationApi notifications,
                      @Value("${ummm.otp.stub-enabled:true}") boolean stubEnabled,
                      @Value("${ummm.otp.stub-code:123456}") String stubCode,
                      @Value("${ummm.otp.token-minutes:30}") long tokenMinutes,
                      @Value("${ummm.otp.email-template:" + DEFAULT_EMAIL_TEMPLATE + "}") String emailTemplate,
                      @Value("${ummm.otp.sms-template:" + DEFAULT_SMS_TEMPLATE + "}") String smsTemplate) {
        this.jwt = jwt;
        this.codes = codes;
        this.notifications = notifications;
        this.stubEnabled = stubEnabled;
        this.stubCode = stubCode;
        this.tokenMinutes = tokenMinutes;
        this.emailTemplate = emailTemplate;
        this.smsTemplate = smsTemplate;
    }

    /** Stub-only constructor kept for tests that build the service by hand. Real mode needs the full constructor. */
    public OtpApiImpl(JwtService jwt, boolean stubEnabled, String stubCode, long tokenMinutes) {
        this(jwt, null, null, stubEnabled, stubCode, tokenMinutes, DEFAULT_EMAIL_TEMPLATE, DEFAULT_SMS_TEMPLATE);
    }

    @Override public void send(String channel, String target, String purpose) {
        if (stubEnabled) {
            log.info("[OTP STUB] would send {} OTP to {} for {}; the stub code is {}", channel, target, purpose, stubCode);
            return;
        }
        requireRealMode();
        String ch = normaliseChannel(channel);
        String to = normaliseTarget(target);
        OtpCodeService.IssuedCode issued = codes.issue(ch, to, purpose);
        try {
            notifications.send(to, ch, "EMAIL".equals(ch) ? emailTemplate : smsTemplate, Map.of(
                    "otp", issued.code(),
                    "purposeText", PURPOSE_TEXT.getOrDefault(purpose, DEFAULT_PURPOSE_TEXT),
                    "validMinutes", issued.validMinutes()));
        } catch (RuntimeException e) {
            codes.cancel(issued.id());
            log.warn("OTP delivery failed for a {} message ({}): {}", ch, purpose, e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "We could not send the code. Please try again later.");
        }
    }

    @Override public String verify(String channel, String target, String purpose, String code) {
        if (stubEnabled) {
            if (!stubCode.equals(code)) throw new IllegalArgumentException(INVALID);
            return jwt.createOtpToken(channel, target, purpose, tokenMinutes);
        }
        requireRealMode();
        String ch = normaliseChannel(channel);
        String to = normaliseTarget(target);
        codes.verify(ch, to, purpose, code);
        return jwt.createOtpToken(ch, to, purpose, tokenMinutes);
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

    private void requireRealMode() {
        if (codes == null || notifications == null) throw new IllegalStateException("The real OTP service is not configured");
    }

    private static String normaliseChannel(String channel) {
        String ch = channel == null ? "" : channel.trim().toUpperCase();
        if (!ch.equals("EMAIL") && !ch.equals("SMS")) throw new IllegalArgumentException("Channel must be EMAIL or SMS");
        return ch;
    }

    private static String normaliseTarget(String target) {
        String t = target == null ? "" : target.trim();
        if (t.isEmpty()) throw new IllegalArgumentException("A valid target is required");
        return t;
    }
}