package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.DraftApi;
import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.dev3.communication.entity.ReminderRule;
import com.ummm.dev3.communication.entity.ReminderTracking;
import com.ummm.dev3.communication.repository.ReminderRuleRepository;
import com.ummm.dev3.communication.repository.ReminderTrackingRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Reminder timing with a fixed clock. */
class ReminderServiceTest {

    private static final Instant START = Instant.parse("2027-01-01T04:00:00Z");

    private final ReminderRuleRepository rules = mock(ReminderRuleRepository.class);
    private final ReminderTrackingRepository tracking = mock(ReminderTrackingRepository.class);
    private final DraftApi drafts = mock(DraftApi.class);
    private final RecipientApi recipients = mock(RecipientApi.class);
    private final EnquiryApi enquiries = mock(EnquiryApi.class);
    private final NotificationApi notifications = mock(NotificationApi.class);

    private void runOn(String now, ReminderTracking item, boolean enabled) {
        when(rules.findAll()).thenReturn(List.of(new ReminderRule("NO_ACTION", 3, enabled)));
        when(tracking.findByTypeAndClosedFalse("NO_ACTION")).thenReturn(List.of(item));
        when(drafts.get("ENQ-1")).thenReturn("{}");
        when(enquiries.get("ENQ-1")).thenReturn(new EnquiryApi.EnquiryDto(
                "ENQ-1", "NEW", null, null, null, null, "Sam", null, null, null, null));
        when(recipients.resolve("ENQ-1", "REMINDER"))
                .thenReturn(new RecipientApi.RecipientResult("a@b.lk", "EMAIL", true, ""));
        new ReminderService(rules, tracking, drafts, recipients, enquiries, notifications,
                Clock.fixed(Instant.parse(now), ZoneOffset.UTC)).runDaily();
    }

    private void verifySends(int count) {
        verify(notifications, times(count)).send(any(), any(), eq("reminder-no-action"), anyMap());
    }

    @Test
    void nothingBeforeTheWaitingPeriod() {
        runOn("2027-01-03T04:00:00Z", new ReminderTracking("ENQ-1", "NO_ACTION", START), true);
        verifySends(0);
    }

    @Test
    void sendsOnTheDueDayOnlyOnce() {
        ReminderTracking item = new ReminderTracking("ENQ-1", "NO_ACTION", START);
        runOn("2027-01-04T03:00:00Z", item, true);
        runOn("2027-01-09T03:00:00Z", item, true);
        verifySends(1);
    }

    @Test
    void disabledRuleSendsNothing() {
        runOn("2027-01-09T04:00:00Z", new ReminderTracking("ENQ-1", "NO_ACTION", START), false);
        verifySends(0);
    }
}
