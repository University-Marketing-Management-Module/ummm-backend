
package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.shared.events.Events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Handles newly created enquiry events and sends confirmation notifications.
 * Called automatically when Dev2 publishes EnquiryCreated.
 * Covers FR-COM-01.
 */
@Component
public class EnquiryCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(EnquiryCreatedListener.class);

    private static final String MESSAGE_TYPE = "ENQUIRY_CONFIRMATION";
    private static final String TEMPLATE_CODE = "enquiry-confirmation";

    private final RecipientApi recipientApi;
    private final EnquiryApi enquiryApi;
    private final NotificationApi notificationApi;

    public EnquiryCreatedListener(
            RecipientApi recipientApi,
            EnquiryApi enquiryApi,
            NotificationApi notificationApi) {

        this.recipientApi = recipientApi;
        this.enquiryApi = enquiryApi;
        this.notificationApi = notificationApi;
    }

    /**
     * Sends an enquiry confirmation to the resolved recipient.
     * Uses the enquiry reference to retrieve applicant details.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleEnquiryCreated(Events.EnquiryCreated event) {
        try {
            notifyRecipient(event);
        } catch (RuntimeException exception) {
            // A mail failure must not undo or fail the action that published the event.
            log.warn("EnquiryCreated notice failed for {}: {}", event.refNo(), exception.getClass().getSimpleName());
        }
    }

    private void notifyRecipient(Events.EnquiryCreated event) {

        RecipientApi.RecipientResult recipient =
                recipientApi.resolve(event.refNo(), MESSAGE_TYPE);

        if (recipient == null || !recipient.allowed()) {
            return;
        }

        if (recipient.to() == null || recipient.to().isBlank()
                || recipient.channel() == null
                || (!"EMAIL".equalsIgnoreCase(recipient.channel())
                && !"SMS".equalsIgnoreCase(recipient.channel()))) {
            return;
        }

        EnquiryApi.EnquiryDto enquiry =
                enquiryApi.get(event.refNo());

        if (enquiry == null) {
            return;
        }

        String applicantName = Stream.of(
                        enquiry.title(),
                        enquiry.firstName(),
                        enquiry.middleName(),
                        enquiry.lastName())
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" "));

        if (applicantName.isBlank()) {
            applicantName = "Applicant";
        }

        Map<String, Object> params = new HashMap<>();
        params.put("applicantName", applicantName);
        params.put("referenceNumber", event.refNo());

        notificationApi.send(
                recipient.to(),
                recipient.channel(),
                TEMPLATE_CODE,
                params);
    }
}
