
package com.ummm.dev3.communication.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationSenderTest {

    @Mock
    private EmailAdapter emailAdapter;

    @Mock
    private SmsAdapter smsAdapter;

    @Mock
    private MessageLogService messageLogService;

    @InjectMocks
    private NotificationSender notificationSender;

    @Test
    void shouldSendEmailNotification() {

        String messageId = notificationSender.sendToConsole(
                "student@example.com",
                "EMAIL",
                "ENQUIRY_CONFIRMATION",
                Map.of("name", "John")
        );

        assertNotNull(messageId);
        verify(emailAdapter).sendEmail(
                eq("student@example.com"),
                eq("ENQUIRY_CONFIRMATION"),
                anyString()
        );

        verifyNoInteractions(smsAdapter);
        verify(messageLogService).saveMessageLog(
        eq(messageId), eq("student@example.com"),
        eq("EMAIL"), eq("ENQUIRY_CONFIRMATION"),
        eq("SENT"), isNull());
    }

    @Test
    void shouldSendSmsNotification() {

        String messageId = notificationSender.sendToConsole(
                "0771234567",
                "SMS",
                "ENQUIRY_CONFIRMATION",
                Map.of("name", "John")
        );

        assertNotNull(messageId);
        verify(smsAdapter).sendSms(
                eq("0771234567"),
                anyString()
        );

        verifyNoInteractions(emailAdapter);
        verify(messageLogService).saveMessageLog(
        eq(messageId), eq("0771234567"),
        eq("SMS"), eq("ENQUIRY_CONFIRMATION"),
        eq("SENT"), isNull());
    }

    @Test
    void shouldRejectUnsupportedChannel() {

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationSender.sendToConsole(
                        "student@example.com",
                        "WHATSAPP",
                        "ENQUIRY_CONFIRMATION",
                        Map.of()
                )
        );

        verifyNoInteractions(emailAdapter, smsAdapter);
        verifyNoInteractions(messageLogService);
    }
    @Test
        void shouldLogFailedEmailDelivery() {

        doThrow(new RuntimeException("Email delivery failed"))
            .when(emailAdapter)
            .sendEmail(eq("student@example.com"),
                    eq("ENQUIRY_CONFIRMATION"), anyString());

        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> notificationSender.sendToConsole(
                    "student@example.com",
                    "EMAIL",
                    "ENQUIRY_CONFIRMATION",
                    Map.of("name", "John")
            )
        );

        assertEquals("Email delivery failed", exception.getMessage());

        verify(messageLogService).saveMessageLog(
            anyString(),
            eq("student@example.com"),
            eq("EMAIL"),
            eq("ENQUIRY_CONFIRMATION"),
            eq("FAILED"),
            eq("Email delivery failed")
        );
    }
}
