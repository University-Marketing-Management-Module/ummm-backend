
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
 * Handles document rejection events and sends clarification notices.
 * Called automatically when Dev4 publishes DocumentRejected.
 * Covers FR-COM-11.
 */
@Component
public class DocumentRejectedListener {

    private static final Logger log = LoggerFactory.getLogger(DocumentRejectedListener.class);

    private static final String MESSAGE_TYPE = "DOCUMENT_UNCLEAR";
    private static final String TEMPLATE_CODE = "document-unclear";

    private final RecipientApi recipientApi;
    private final EnquiryApi enquiryApi;
    private final NotificationApi notificationApi;

    public DocumentRejectedListener(
            RecipientApi recipientApi,
            EnquiryApi enquiryApi,
            NotificationApi notificationApi) {

        this.recipientApi = recipientApi;
        this.enquiryApi = enquiryApi;
        this.notificationApi = notificationApi;
    }

    /**
     * Sends a document clarification notice to the resolved recipient.
     * Retrieves applicant details using the application reference number.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleDocumentRejected(Events.DocumentRejected event) {
        try {
            notifyRecipient(event);
        } catch (RuntimeException exception) {
            // A mail failure must not undo or fail the action that published the event.
            log.warn("DocumentRejected notice failed for {}: {}", event.refNo(), exception.getClass().getSimpleName());
        }
    }

    private void notifyRecipient(Events.DocumentRejected event) {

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

        String remarks = event.remarks() == null
                || event.remarks().isBlank()
                ? "Please review and resubmit the document."
                : event.remarks();

        Map<String, Object> params = new HashMap<>();
        params.put("applicantName", applicantName);
        params.put("referenceNumber", event.refNo());
        params.put("remarks", remarks);

        notificationApi.send(
                recipient.to(),
                recipient.channel(),
                TEMPLATE_CODE,
                params);
    }
}
