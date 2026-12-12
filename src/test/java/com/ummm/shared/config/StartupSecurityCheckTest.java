package com.ummm.shared.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StartupSecurityCheckTest {
    private static final String DEFAULT_SECRET = "change-me-change-me-change-me-change-me";
    private static final String GOOD_SECRET = "a-real-secret-with-more-than-32-characters-1234";

    @Test void strictModeRejectsTheDefaults() {
        assertThrows(IllegalStateException.class, () -> new StartupSecurityCheck(true, DEFAULT_SECRET, true, true));
    }

    @Test void strictModeRejectsAShortSecret() {
        assertThrows(IllegalStateException.class, () -> new StartupSecurityCheck(true, "short", false, false));
    }

    @Test void strictModeAcceptsSafeSettings() {
        assertDoesNotThrow(() -> new StartupSecurityCheck(true, GOOD_SECRET, false, false));
    }

    @Test void relaxedModeOnlyWarns() {
        assertDoesNotThrow(() -> new StartupSecurityCheck(false, DEFAULT_SECRET, true, true));
    }
}