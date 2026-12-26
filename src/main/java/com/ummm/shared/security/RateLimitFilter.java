package com.ummm.shared.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per-client-IP rate limits for the public endpoints (SRS 2.6). Over the limit the caller gets 429 in the common error shape.
 * Runs after the Spring Security chain (order 0) so CORS headers are already on the response.
 * Counters are in memory per instance and reset on restart. Per-email and per-phone OTP limits live in the OTP service. Owner: Dev1.
 */
@Component
@Order(0)
public class RateLimitFilter extends OncePerRequestFilter {
    /** One limit: requests with this method and one of these paths share a counter per client. */
    record Rule(String name, String method, List<String> paths, int limit, Duration window) {}

    private static final AntPathMatcher MATCHER = new AntPathMatcher();
    private static final String BODY =
            "{\"status\":429,\"code\":\"TOO_MANY_REQUESTS\",\"message\":\"Too many requests. Please wait and try again.\",\"fields\":{}}";

    private final boolean enabled;
    private final Clock clock;
    private final List<Rule> rules;
    private final long longestWindowMillis;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private volatile long lastSweep;

    @Autowired
    public RateLimitFilter(
            @Value("${ummm.rate-limit.enabled:true}") boolean enabled,
            @Value("${ummm.rate-limit.auth-per-minute:10}") int authPerMinute,
            @Value("${ummm.rate-limit.otp-send-per-ten-minutes:10}") int otpSendPerTenMinutes,
            @Value("${ummm.rate-limit.otp-verify-per-minute:10}") int otpVerifyPerMinute,
            @Value("${ummm.rate-limit.public-form-per-minute:20}") int publicFormPerMinute) {
        this(enabled, Clock.systemUTC(), defaultRules(authPerMinute, otpSendPerTenMinutes, otpVerifyPerMinute, publicFormPerMinute));
    }

    RateLimitFilter(boolean enabled, Clock clock, List<Rule> rules) {
        this.enabled = enabled;
        this.clock = clock;
        this.rules = rules;
        this.longestWindowMillis = rules.stream().mapToLong(r -> r.window().toMillis()).max().orElse(60_000L);
    }

    static List<Rule> defaultRules(int auth, int otpSend, int otpVerify, int publicForm) {
        return List.of(
                new Rule("auth", "POST",
                        List.of("/api/v1/auth/login", "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password"),
                        Math.max(1, auth), Duration.ofMinutes(1)),
                new Rule("otp-send", "POST", List.of("/api/v1/otp/send"), Math.max(1, otpSend), Duration.ofMinutes(10)),
                new Rule("otp-verify", "POST", List.of("/api/v1/otp/verify"), Math.max(1, otpVerify), Duration.ofMinutes(1)),
                new Rule("public-forms", "POST",
                        List.of("/api/v1/enquiries", "/api/v1/enquiries/duplicate-check", "/api/v1/enquiries/status",
                                "/api/v1/enquiries/*/start-application"),
                        Math.max(1, publicForm), Duration.ofMinutes(1)));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (enabled) {
            Rule rule = match(request);
            if (rule != null) {
                String client = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
                long retryAfterSeconds = check(rule, client);
                if (retryAfterSeconds > 0) {
                    response.setStatus(429);
                    response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write(BODY);
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }

    private Rule match(HttpServletRequest request) {
        String path = request.getRequestURI();
        for (Rule rule : rules) {
            if (rule.method().equalsIgnoreCase(request.getMethod())
                    && rule.paths().stream().anyMatch(p -> MATCHER.match(p, path))) {
                return rule;
            }
        }
        return null;
    }

    /** Returns 0 when the request is allowed (and counted), otherwise the seconds to wait. Blocked requests are not counted. */
    private long check(Rule rule, String client) {
        long now = clock.millis();
        sweep(now);
        Deque<Long> window = hits.computeIfAbsent(rule.name() + ":" + client, k -> new ArrayDeque<>());
        long windowMillis = rule.window().toMillis();
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst() <= now - windowMillis) window.pollFirst();
            if (window.size() >= rule.limit()) {
                long waitMillis = window.peekFirst() + windowMillis - now;
                return Math.max(1, (waitMillis + 999) / 1000);
            }
            window.addLast(now);
            return 0;
        }
    }

    /** At most once a minute, forget clients whose last request is older than the longest window. */
    private void sweep(long now) {
        if (now - lastSweep < 60_000) return;
        lastSweep = now;
        long cutoff = now - longestWindowMillis;
        hits.values().removeIf(d -> {
            synchronized (d) {
                return d.isEmpty() || d.peekLast() <= cutoff;
            }
        });
    }
}