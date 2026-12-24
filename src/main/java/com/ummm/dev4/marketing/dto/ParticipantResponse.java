package com.ummm.dev4.marketing.dto;

import java.time.Instant;

// One registered participant of an event.
public record ParticipantResponse(String refNo, boolean attended, Instant registeredAt) {
}