package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.DraftApi;
import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.dev3.communication.entity.ReminderRule;
import com.ummm.dev3.communication.entity.ReminderTracking;
import com.ummm.dev3.communication.repository.ReminderRuleRepository;
import com.ummm.dev3.communication.repository.ReminderTrackingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Daily reminders (FR-COM-02, 04). Called by the scheduler and ReminderEventListener.
 * NO_ACTION and DRAFT are sent once; UNPAID repeats until payment.
 */
@Service
public class ReminderService {

    public static final String NO_ACTION = "NO_ACTION";
    public static final String DRAFT = "DRAFT";
    public static final String UNPAID = "UNPAID";

    private static final ZoneId ZONE = ZoneId.of("Asia/Colombo");
    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private final ReminderRuleRepository rules;
    private final ReminderTrackingRepository tracking;
    private final DraftApi draftApi;
    private final RecipientApi recipientApi;
    private final EnquiryApi enquiryApi;
    private final NotificationApi notificationApi;
    private final Clock clock;

    @Autowired
    public ReminderService(ReminderRuleRepository rules, ReminderTrackingRepository tracking,
                           DraftApi draftApi, RecipientApi recipientApi, EnquiryApi enquiryApi,
                           NotificationApi notificationApi) {
        this(rules, tracking, draftApi, recipientApi, enquiryApi, notificationApi, Clock.systemUTC());
    }

    ReminderService(ReminderRuleRepository rules, ReminderTrackingRepository tracking,
                    DraftApi draftApi, RecipientApi recipientApi, EnquiryApi enquiryApi,
                    NotificationApi notificationApi, Clock clock) {
        this.rules = rules;
        this.tracking = tracking;
        this.draftApi = draftApi;
        this.recipientApi = recipientApi;
        this.enquiryApi = enquiryApi;
        this.notificationApi = notificationApi;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void open(String refNo, String type) {
        if (tracking.findByRefNoAndType(refNo, type).isEmpty()) {
            tracking.save(new ReminderTracking(refNo, type, clock.instant()));
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void close(String refNo, String type) {
        tracking.findByRefNoAndType(refNo, type).ifPresent(item -> {
            item.close();
            tracking.save(item);
        });
    }

    @Scheduled(cron = "${ummm.reminders.cron:0 0 9 * * *}", zone = "Asia/Colombo")
    public void runDaily() {
        for (ReminderRule rule : rules.findAll()) {
            if (!rule.isEnabled()) {
                continue;
            }
            if (DRAFT.equals(rule.getCode())) {
                remindDrafts(rule);
            } else {
                for (ReminderTracking item : tracking.findByTypeAndClosedFalse(rule.getCode())) {
                    if (isDue(item, rule)) {
                        remind(item);
                    }
                }
            }
        }
    }

    private boolean isDue(ReminderTracking item, ReminderRule rule) {
        if (!UNPAID.equals(item.getType()) && item.getSentCount() > 0) {
            return false;
        }
        Instant from = item.getLastSentAt() != null ? item.getLastSentAt() : item.getWaitingSince();
        LocalDate dueOn = LocalDate.ofInstant(from, ZONE).plusDays(rule.getWaitingDays());
        return !LocalDate.now(clock.withZone(ZONE)).isBefore(dueOn);
    }

    private void remindDrafts(ReminderRule rule) {
        // Drafts last changed on or before (today - waitingDays).
        Instant cutoff = LocalDate.now(clock.withZone(ZONE))
                .minusDays(rule.getWaitingDays() - 1L).atStartOfDay(ZONE).toInstant();
        for (String refNo : draftApi.listUnsubmitted(cutoff)) {
            ReminderTracking item = tracking.findByRefNoAndType(refNo, DRAFT)
                    .orElseGet(() -> tracking.save(new ReminderTracking(
                            refNo, DRAFT, clock.instant().minus(rule.getWaitingDays(), ChronoUnit.DAYS))));
            if (!item.isClosed() && item.getSentCount() == 0) {
                remind(item);
            }
        }
    }

    private void remind(ReminderTracking item) {
        try {
            EnquiryApi.EnquiryDto enquiry = enquiryApi.get(item.getRefNo());
            boolean rejected = "REJECTED".equalsIgnoreCase(enquiry.status());
            // Someone who has started a draft has taken action; the DRAFT rule covers them.
            boolean started = NO_ACTION.equals(item.getType()) && !"{}".equals(draftApi.get(item.getRefNo()));
            if (rejected || started) {
                item.close();
                tracking.save(item);
                return;
            }
            RecipientApi.RecipientResult recipient = recipientApi.resolve(item.getRefNo(), "REMINDER");
            if (recipient == null || !recipient.allowed()) {
                return;
            }
            String name = enquiry.firstName() == null ? "Applicant" : enquiry.firstName();
            notificationApi.send(recipient.to(), recipient.channel(), template(item.getType()),
                    Map.of("applicantName", name, "referenceNumber", item.getRefNo()));
            item.markSent(clock.instant());
            tracking.save(item);
        } catch (RuntimeException exception) {
            // One bad row must not stop the run; it is tried again tomorrow.
            log.warn("Reminder {} failed for {}: {}", item.getType(), item.getRefNo(),
                    exception.getClass().getSimpleName());
        }
    }

    private static String template(String type) {
        return switch (type) {
            case NO_ACTION -> "reminder-no-action";
            case DRAFT -> "reminder-draft";
            case UNPAID -> "reminder-unpaid";
            default -> throw new IllegalArgumentException("Unknown reminder type: " + type);
        };
    }
}
