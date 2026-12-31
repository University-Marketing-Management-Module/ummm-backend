package com.ummm.dev3.communication.dto;

import java.time.LocalDate;

/** Engagement numbers for a date range (FR-COM-10). deliveryRate is 0 to 1. */
public record EngagementReport(LocalDate from, LocalDate to, long messagesSent, long messagesFailed,
                               double deliveryRate, long remindersSent, long chatbotSessions,
                               long escalations) {
}
