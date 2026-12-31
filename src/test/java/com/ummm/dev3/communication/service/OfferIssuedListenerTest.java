
package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.shared.events.Events;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OfferIssuedListenerTest {

    @Mock
    private RecipientApi recipientApi;

    @Mock
    private EnquiryApi enquiryApi;

    private FakeNotificationSender fakeNotificationSender;
    private OfferIssuedListener listener;

    @BeforeEach
    void setUp() {
        fakeNotificationSender = new FakeNotificationSender();

        listener = new OfferIssuedListener(
                recipientApi,
                enquiryApi,
                fakeNotificationSender
        );
    }

    private Events.OfferIssued createEvent() {
        return new Events.OfferIssued(10L, "ENQ-1042");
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
    void shouldSendOfferNotificationEmail() {

        when(recipientApi.resolve(
                "ENQ-1042", "OFFER_ISSUED"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042"))
                .thenReturn(createEnquiry());

        listener.handleOfferIssued(createEvent());

        assertEquals(1,
                fakeNotificationSender.getSentNotifications().size());

        var notification =
                fakeNotificationSender.getSentNotifications().get(0);

        assertEquals("student@example.com", notification.to());
        assertEquals("EMAIL", notification.channel());
        assertEquals("offer-issued", notification.templateCode());

        assertEquals(
                "Mr John David Perera",
                notification.params().get("applicantName"));

        assertEquals(
                "ENQ-1042",
                notification.params().get("referenceNumber"));

        verify(recipientApi).resolve(
                "ENQ-1042", "OFFER_ISSUED");

        verify(enquiryApi).get("ENQ-1042");
    }

    @Test
    void shouldSendOfferNotificationSms() {

        when(recipientApi.resolve(
                "ENQ-1042", "OFFER_ISSUED"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "+94771234567",
                        "SMS",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042"))
                .thenReturn(createEnquiry());

        listener.handleOfferIssued(createEvent());

        var notification =
                fakeNotificationSender.getSentNotifications().get(0);

        assertEquals("+94771234567", notification.to());
        assertEquals("SMS", notification.channel());
        assertEquals("offer-issued", notification.templateCode());
    }

    @Test
    void shouldNotSendWhenRecipientIsNotAllowed() {

        when(recipientApi.resolve(
                "ENQ-1042", "OFFER_ISSUED"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        false,
                        "Not allowed"
                ));

        listener.handleOfferIssued(createEvent());

        assertTrue(
                fakeNotificationSender.getSentNotifications().isEmpty());

        verifyNoInteractions(enquiryApi);
    }

    @Test
    void shouldNotSendWhenEnquiryDoesNotExist() {

        when(recipientApi.resolve(
                "ENQ-1042", "OFFER_ISSUED"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042")).thenReturn(null);

        listener.handleOfferIssued(createEvent());

        assertTrue(
                fakeNotificationSender.getSentNotifications().isEmpty());
    }
}
