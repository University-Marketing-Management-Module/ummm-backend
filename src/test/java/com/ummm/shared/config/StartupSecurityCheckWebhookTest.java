package com.ummm.shared.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** A weak or default payment webhook secret must stop the app in strict mode. No Spring context and no database needed. Owner: Dev1. */
class StartupSecurityCheckWebhookTest {
    private static final String GOOD_JWT = "a-real-secret-with-more-than-32-characters-1234";
    private static final String GOOD_WEBHOOK = "a-real-webhook-secret-1234";

    @Test void strictModeRejectsTheDefaultWebhookSecret() {
        assertThrows(IllegalStateException.class, () -> new StartupSecurityCheck(true, GOOD_JWT, false, false, "dev"));
    }

    @Test void strictModeRejectsABlankOrShortWebhookSecret() {
        assertThrows(IllegalStateException.class, () -> new StartupSecurityCheck(true, GOOD_JWT, false, false, ""));
        assertThrows(IllegalStateException.class, () -> new StartupSecurityCheck(true, GOOD_JWT, false, false, "short-secret"));
    }

    @Test void strictModeAcceptsAStrongWebhookSecret() {
        assertDoesNotThrow(() -> new StartupSecurityCheck(true, GOOD_JWT, false, false, GOOD_WEBHOOK));
    }

    @Test void relaxedModeOnlyWarnsAboutAWeakWebhookSecret() {
        assertDoesNotThrow(() -> new StartupSecurityCheck(false, GOOD_JWT, false, false, "dev"));
    }
}