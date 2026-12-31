
package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.dev4.payment.api.PaymentApi;
import com.ummm.shared.enums.PaymentStatus;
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
 * Handles successful payment events and sends payment confirmations.
 * Called automatically when Dev4 publishes PaymentPaid.
 * Covers FR-PAY-08 and FR-COM-12.
 */
@Component
public class PaymentPaidListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentPaidListener.class);

    private static final String MESSAGE_TYPE = "PAYMENT_CONFIRMATION";
    private static final String TEMPLATE_CODE = "payment-confirmation";

    private final PaymentApi paymentApi;
    private final RecipientApi recipientApi;
    private final EnquiryApi enquiryApi;
    private final NotificationApi notificationApi;

    public PaymentPaidListener(
            PaymentApi paymentApi,
            RecipientApi recipientApi,
            EnquiryApi enquiryApi,
            NotificationApi notificationApi) {

        this.paymentApi = paymentApi;
        this.recipientApi = recipientApi;
        this.enquiryApi = enquiryApi;
        this.notificationApi = notificationApi;
    }

    /**
     * Verifies payment status and sends a confirmation notification.
     * Retrieves applicant details using the application reference number.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handlePaymentPaid(Events.PaymentPaid event) {
        try {
            notifyRecipient(event);
        } catch (RuntimeException exception) {
            // A mail failure must not undo or fail the action that published the event.
            log.warn("PaymentPaid notice failed for {}: {}", event.refNo(), exception.getClass().getSimpleName());
        }
    }

    private void notifyRecipient(Events.PaymentPaid event) {

        PaymentStatus paymentStatus =
                paymentApi.status(event.applicationId());

        if (paymentStatus != PaymentStatus.PAID) {
            return;
        }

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
