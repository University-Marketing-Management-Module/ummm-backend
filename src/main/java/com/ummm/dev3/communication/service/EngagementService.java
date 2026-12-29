package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.dto.EngagementReport;
import com.ummm.dev3.communication.repository.ChatbotConversationRepository;
import com.ummm.dev3.communication.repository.MessageLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Counts messages, reminders and chats. Called by EngagementController (FR-COM-10). */
@Service
public class EngagementService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Colombo");

    private final MessageLogRepository messages;
    private final ChatbotConversationRepository conversations;

    public EngagementService(MessageLogRepository messages, ChatbotConversationRepository conversations) {
        this.messages = messages;
        this.conversations = conversations;
    }

    /** Both dates are inclusive. Without dates the last 30 days are used. */
    public EngagementReport report(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(ZONE);
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("The from date must not be after the to date.");
        }
        OffsetDateTime a = start.atStartOfDay(ZONE).toOffsetDateTime();
        OffsetDateTime b = end.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();

        long sent = messages.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan("SENT", a, b);
        long failed = messages.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan("FAILED", a, b);
        double rate = sent + failed == 0 ? 0 : (double) sent / (sent + failed);
        return new EngagementReport(start, end, sent, failed, rate,
                messages.countByTemplateCodeStartingWithAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        "reminder-", "SENT", a, b),
                conversations.countByStartedAtGreaterThanEqualAndStartedAtLessThan(a, b),
                conversations.countByHandoverRequestedTrueAndStartedAtGreaterThanEqualAndStartedAtLessThan(a, b));
    }
}
