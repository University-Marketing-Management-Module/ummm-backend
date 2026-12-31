
package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.payment.api.PaymentApi;
import com.ummm.shared.enums.PaymentStatus;
import com.ummm.shared.events.Events;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentPaidListenerTest {

    @Mock
    private PaymentApi paymentApi;

    @Mock
    private RecipientApi recipientApi;

    @Mock
    private EnquiryApi enquiryApi;

    private FakeNotificationSender fakeNotificationSender;
    private PaymentPaidListener listener;

    @BeforeEach
    void setUp() {
        fakeNotificationSender = new FakeNotificationSender();

        listener = new PaymentPaidListener(
                paymentApi,
                recipientApi,
                enquiryApi,
                fakeNotificationSender
        );
    }

    private Events.PaymentPaid createEvent() {
        return new Events.PaymentPaid(10L, "ENQ-1042");
    }

    private EnquiryApi.EnquiryDto createEnquiry() {
        return new EnquiryApi.EnquiryDto(
                "ENQ-1042",
                "NEW",
                "ONLINE",
                "IT",
                "WEBSITE",
                "Mr",
                "John",
                "David",
                "Perera",
                "ADULT",
                "Interested in IT"
        );
    }

    @Test
    void shouldSendPaymentConfirmationEmail() {

        when(paymentApi.status(10L))
                .thenReturn(PaymentStatus.PAID);

        when(recipientApi.resolve(
                "ENQ-1042", "PAYMENT_CONFIRMATION"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042"))
                .thenReturn(createEnquiry());

        listener.handlePaymentPaid(createEvent());

        assertEquals(1,
                fakeNotificationSender.getSentNotifications().size());

        var notification =
                fakeNotificationSender.getSentNotifications().get(0);

        assertEquals("student@example.com", notification.to());
        assertEquals("EMAIL", notification.channel());
        assertEquals("payment-confirmation", notification.templateCode());

        assertEquals(
                "Mr John David Perera",
                notification.params().get("applicantName"));

        assertEquals(
                "ENQ-1042",
                notification.params().get("referenceNumber"));

        verify(paymentApi).status(10L);

        verify(recipientApi).resolve(
                "ENQ-1042", "PAYMENT_CONFIRMATION");

        verify(enquiryApi).get("ENQ-1042");
    }

    @Test
    void shouldSendPaymentConfirmationSms() {

        when(paymentApi.status(10L))
                .thenReturn(PaymentStatus.PAID);

        when(recipientApi.resolve(
                "ENQ-1042", "PAYMENT_CONFIRMATION"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "+94771234567",
                        "SMS",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042"))
                .thenReturn(createEnquiry());

        listener.handlePaymentPaid(createEvent());

        var notification =
                fakeNotificationSender.getSentNotifications().get(0);

        assertEquals("+94771234567", notification.to());
        assertEquals("SMS", notification.channel());
        assertEquals("payment-confirmation", notification.templateCode());
    }

    @Test
    void shouldNotSendWhenPaymentIsNotPaid() {

        when(paymentApi.status(10L))
                .thenReturn(PaymentStatus.PENDING);

        listener.handlePaymentPaid(createEvent());

        assertTrue(
                fakeNotificationSender.getSentNotifications().isEmpty());

        verifyNoInteractions(recipientApi, enquiryApi);
    }

    @Test
    void shouldNotSendWhenRecipientIsNotAllowed() {

        when(paymentApi.status(10L))
                .thenReturn(PaymentStatus.PAID);

        when(recipientApi.resolve(
                "ENQ-1042", "PAYMENT_CONFIRMATION"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        false,
                        "Not allowed"
                ));

        listener.handlePaymentPaid(createEvent());

        assertTrue(
                fakeNotificationSender.getSentNotifications().isEmpty());

        verifyNoInteractions(enquiryApi);
    }

    @Test
    void shouldNotSendWhenEnquiryDoesNotExist() {

        when(paymentApi.status(10L))
                .thenReturn(PaymentStatus.PAID);

        when(recipientApi.resolve(
                "ENQ-1042", "PAYMENT_CONFIRMATION"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042")).thenReturn(null);

        listener.handlePaymentPaid(createEvent());

        assertTrue(
                fakeNotificationSender.getSentNotifications().isEmpty());
    }
}
