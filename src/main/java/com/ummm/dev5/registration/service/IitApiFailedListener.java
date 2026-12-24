package com.ummm.dev5.registration.service;

import com.ummm.dev5.registration.dto.IitStatusResponse;
import com.ummm.shared.events.Events;
import java.time.Duration;
import java.time.Instant;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/** Remembers the latest IIT API failure. Kept in memory, so a restart clears it. CFG-04. */
@Service
public class IitApiFailedListener {

    /** How long the warning stays after the last failure. */
    private static final Duration BANNER_TIME = Duration.ofMinutes(15);

    // One record holds both values, so a reader never sees half an update
    private record Failure(Instant at, String reason) {}

    // volatile: other request threads see the newest value
    private volatile Failure latest;

    /** Spring calls this automatically when IitApiFailed is published. */
    @EventListener
    public void onIitFailure(Events.IitApiFailed event) {
        latest = new Failure(Instant.now(), event.reason());
    }

    /** The banner shows only if the last failure is recent. */
    public IitStatusResponse status() {
        Failure failure = latest;
        if (failure == null) {
            return new IitStatusResponse(false, null, null);   // nothing has failed
        }
        boolean show = failure.at().isAfter(Instant.now().minus(BANNER_TIME));
        return new IitStatusResponse(show, failure.at(), show ? failure.reason() : null);
    }
}