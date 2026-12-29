package com.ummm.dev3.communication.service;

import com.ummm.shared.events.Events;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Opens and closes reminders from other modules' events (FR-COM-02, 04). */
@Component
public class ReminderEventListener {

    private static final Logger log = LoggerFactory.getLogger(ReminderEventListener.class);

    private final ReminderService reminders;

    public ReminderEventListener(ReminderService reminders) {
        this.reminders = reminders;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEnquiryCreated(Events.EnquiryCreated event) {
        safely(event.refNo(), () -> reminders.open(event.refNo(), ReminderService.NO_ACTION));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onApplicationSubmitted(Events.ApplicationSubmitted event) {
        safely(event.refNo(), () -> {
            reminders.close(event.refNo(), ReminderService.NO_ACTION);
            reminders.close(event.refNo(), ReminderService.DRAFT);
            reminders.open(event.refNo(), ReminderService.UNPAID);
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPaymentPaid(Events.PaymentPaid event) {
        safely(event.refNo(), () -> reminders.close(event.refNo(), ReminderService.UNPAID));
    }

    private void safely(String refNo, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            log.warn("Reminder update failed for {}: {}", refNo, exception.getClass().getSimpleName());
        }
    }
}
