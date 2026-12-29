package com.ummm.dev3.communication.dto;

/** One reminder rule in GET and PUT /admin/reminder-rules. */
public record ReminderRuleDto(String code, int waitingDays, boolean enabled) {
}
