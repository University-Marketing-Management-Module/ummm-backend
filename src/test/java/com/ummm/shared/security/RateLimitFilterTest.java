package com.ummm.shared.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** Rate limit rules with a controllable clock. No Spring context and no database needed. Owner: Dev1. */
class RateLimitFilterTest {
    static class TestClock extends Clock {
        long millis;
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(millis); }
    }

    private static final String LOGIN = "/api/v1/auth/login";
    private static final String OTP_SEND = "/api/v1/otp/send";

    private final TestClock clock = new TestClock();
    private final List<RateLimitFilter.Rule> rules = List.of(
            new RateLimitFilter.Rule("login", "POST", List.of(LOGIN), 3, Duration.ofMinutes(1)),
            new RateLimitFilter.Rule("otp", "POST", List.of(OTP_SEND), 2, Duration.ofMinutes(10)));
    private final RateLimitFilter filter = new RateLimitFilter(true, clock, rules);

    private MockHttpServletResponse call(RateLimitFilter f, String method, String path, String ip) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        f.doFilter(request, response, new MockFilterChain());
        return response;
    }

    private MockHttpServletResponse post(String path, String ip) throws Exception { return call(filter, "POST", path, ip); }

    @Test void allowsRequestsUpToTheLimitThenReturns429() throws Exception {
        for (int i = 0; i < 3; i++) assertEquals(200, post(LOGIN, "1.1.1.1").getStatus());
        MockHttpServletResponse blocked = post(LOGIN, "1.1.1.1");
        assertEquals(429, blocked.getStatus());
        assertEquals("60", blocked.getHeader("Retry-After"));
        assertTrue(blocked.getContentAsString().contains("\"code\":\"TOO_MANY_REQUESTS\""));
        assertTrue(blocked.getContentAsString().contains("\"fields\":{}"));
        assertTrue(blocked.getContentType().startsWith("application/json"));
    }

    @Test void theWindowSlidesAndRequestsAreAllowedAgain() throws Exception {
        for (int i = 0; i < 3; i++) post(LOGIN, "1.1.1.1");
        assertEquals(429, post(LOGIN, "1.1.1.1").getStatus());
        clock.millis = 60_001;
        assertEquals(200, post(LOGIN, "1.1.1.1").getStatus());
    }

    @Test void retryAfterCountsDown() throws Exception {
        for (int i = 0; i < 3; i++) post(LOGIN, "1.1.1.1");
        clock.millis = 30_000;
        assertEquals("30", post(LOGIN, "1.1.1.1").getHeader("Retry-After"));
    }

    @Test void blockedRequestsDoNotExtendTheWindow() throws Exception {
        for (int i = 0; i < 3; i++) post(LOGIN, "1.1.1.1");
        clock.millis = 59_000;
        for (int i = 0; i < 5; i++) assertEquals(429, post(LOGIN, "1.1.1.1").getStatus());
        clock.millis = 60_001;
        assertEquals(200, post(LOGIN, "1.1.1.1").getStatus());
    }

    @Test void eachClientHasItsOwnCounter() throws Exception {
        for (int i = 0; i < 3; i++) post(LOGIN, "1.1.1.1");
        assertEquals(429, post(LOGIN, "1.1.1.1").getStatus());
        assertEquals(200, post(LOGIN, "2.2.2.2").getStatus());
    }

    @Test void eachRuleHasItsOwnCounter() throws Exception {
        for (int i = 0; i < 3; i++) post(LOGIN, "1.1.1.1");
        assertEquals(429, post(LOGIN, "1.1.1.1").getStatus());
        assertEquals(200, post(OTP_SEND, "1.1.1.1").getStatus());
    }

    @Test void otherPathsAndMethodsAreNotLimited() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertEquals(200, call(filter, "GET", LOGIN, "1.1.1.1").getStatus());
            assertEquals(200, call(filter, "POST", "/api/v1/courses", "1.1.1.1").getStatus());
        }
    }

    @Test void aDisabledFilterLetsEverythingThrough() throws Exception {
        RateLimitFilter off = new RateLimitFilter(false, clock, rules);
        for (int i = 0; i < 10; i++) assertEquals(200, call(off, "POST", LOGIN, "1.1.1.1").getStatus());
        assertNull(call(off, "POST", LOGIN, "1.1.1.1").getHeader("Retry-After"));
    }
}