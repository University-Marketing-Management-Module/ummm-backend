package com.ummm.shared.config;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Checks settings that are only safe on a local machine. Owner: Dev1.
 * Not strict (default): logs a warning. ummm.security.strict=true (set UMMM_SECURITY_STRICT=true): the app refuses to start.
 * Use strict mode in any shared or deployed environment. It needs the real OTP service, which comes in Sprint 2.
 */
@Component
public class StartupSecurityCheck {
    private static final Logger log = LoggerFactory.getLogger(StartupSecurityCheck.class);

    public StartupSecurityCheck(@Value("${ummm.security.strict:false}") boolean strict,
                                @Value("${ummm.jwt-secret}") String jwtSecret,
                                @Value("${ummm.seed.enabled:true}") boolean seedEnabled,
                                @Value("${ummm.otp.stub-enabled:true}") boolean otpStubEnabled) {
        List<String> problems = new ArrayList<>();
        if (jwtSecret == null || jwtSecret.length() < 32 || jwtSecret.startsWith("change-me")) {
            problems.add("JWT_SECRET is missing, shorter than 32 characters or still the default");
        }
        if (seedEnabled) problems.add("ummm.seed.enabled is true (creates a known admin account)");
        if (otpStubEnabled) problems.add("ummm.otp.stub-enabled is true (accepts a fixed OTP code)");

        if (problems.isEmpty()) return;
        String message = "Unsafe configuration: " + String.join("; ", problems);
        if (strict) throw new IllegalStateException(message);
        log.warn("{} (fine on a local machine; set UMMM_SECURITY_STRICT=true elsewhere)", message);
    }
}