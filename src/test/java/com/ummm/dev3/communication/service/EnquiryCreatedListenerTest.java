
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
class EnquiryCreatedListenerTest {

    @Mock
    private RecipientApi recipientApi;

    @Mock
    private EnquiryApi enquiryApi;

    private FakeNotificationSender fakeNotificationSender;
    private EnquiryCreatedListener listener;

    @BeforeEach
    void setUp() {
        fakeNotificationSender = new FakeNotificationSender();

        listener = new EnquiryCreatedListener(
                recipientApi,
                enquiryApi,
                fakeNotificationSender
        );
    }

    @Test
    void shouldSendEnquiryConfirmation() {

        Events.EnquiryCreated event =
                new Events.EnquiryCreated("ENQ-1042", "ONLINE");

        when(recipientApi.resolve(
                "ENQ-1042", "ENQUIRY_CONFIRMATION"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042"))
                .thenReturn(new EnquiryApi.EnquiryDto(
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
                ));

        listener.handleEnquiryCreated(event);

        assertEquals(1,
                fakeNotificationSender.getSentNotifications().size());

        var notification =
                fakeNotificationSender.getSentNotifications().get(0);

        assertEquals("student@example.com", notification.to());
        assertEquals("EMAIL", notification.channel());
        assertEquals("enquiry-confirmation", notification.templateCode());

        assertEquals(
                "Mr John David Perera",
                notification.params().get("applicantName"));

        assertEquals(
                "ENQ-1042",
                notification.params().get("referenceNumber"));

        verify(recipientApi).resolve(
                "ENQ-1042", "ENQUIRY_CONFIRMATION");

        verify(enquiryApi).get("ENQ-1042");
    }

    @Test
    void shouldNotSendNotificationWhenRecipientIsNotAllowed() {

        Events.EnquiryCreated event =
                new Events.EnquiryCreated("ENQ-1042", "ONLINE");

        when(recipientApi.resolve(
                "ENQ-1042", "ENQUIRY_CONFIRMATION"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        false,
                        "Not allowed"
                ));

        listener.handleEnquiryCreated(event);

        assertTrue(
                fakeNotificationSender.getSentNotifications().isEmpty());

        verifyNoInteractions(enquiryApi);
    }

    @Test
    void shouldNotSendNotificationWhenEnquiryDoesNotExist() {

        Events.EnquiryCreated event =
                new Events.EnquiryCreated("ENQ-1042", "ONLINE");

        when(recipientApi.resolve(
                "ENQ-1042", "ENQUIRY_CONFIRMATION"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(enquiryApi.get("ENQ-1042")).thenReturn(null);

        listener.handleEnquiryCreated(event);

        assertTrue(
                fakeNotificationSender.getSentNotifications().isEmpty());
    }
}
