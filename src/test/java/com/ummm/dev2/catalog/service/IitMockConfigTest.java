package com.ummm.dev2.catalog.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests reference-counted WireMock sharing in {@link IitMockConfig} across multiple contexts.
 * FR-CFG-01.
 */
class IitMockConfigTest {

    @Test
    void CFG01_multipleConfigsOnSamePortShareWireMockWithoutBindFailure() {
        IitMockConfig first = new IitMockConfig(0, "dev");
        IitMockConfig second = null;
        try {
            first.start();
            int port = first.getBoundPort();
            assertTrue(port > 0);
            assertTrue(first.isRunning());

            second = new IitMockConfig(port, "dev");
            second.start();
            assertTrue(second.isRunning());
            assertEquals(port, second.getBoundPort());

            first.stop();
            assertFalse(first.isRunning());
            assertTrue(second.isRunning(), "Server must stay running while second context is active");

            second.stop();
            assertFalse(second.isRunning());
        } finally {
            first.stop();
            if (second != null) {
                second.stop();
            }
        }
    }
}
