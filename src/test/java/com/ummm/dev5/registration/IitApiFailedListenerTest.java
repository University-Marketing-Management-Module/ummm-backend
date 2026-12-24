package com.ummm.dev5.registration;

import static org.junit.jupiter.api.Assertions.*;

import com.ummm.dev5.registration.service.IitApiFailedListener;
import com.ummm.shared.events.Events;
import org.junit.jupiter.api.Test;

class IitApiFailedListenerTest {

    private final IitApiFailedListener listener = new IitApiFailedListener();

    @Test
    void CFG04_no_banner_before_any_failure() {
        assertFalse(listener.status().showBanner());
    }

    @Test
    void CFG04_banner_shows_after_a_failure() {
        listener.onIitFailure(new Events.IitApiFailed("/courses", "timeout"));

        assertTrue(listener.status().showBanner());
        assertEquals("timeout", listener.status().reason());
    }
}