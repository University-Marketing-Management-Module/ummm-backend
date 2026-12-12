
package com.ummm.dev3.communication.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationSenderTest {

    @Mock
    private EmailAdapter emailAdapter;

    @Mock
    private SmsAdapter smsAdapter;

    @Mock
    private MessageLogService messageLogService;

    @Mock
    private NotificationTemplateService templateService;

    @InjectMocks
    private NotificationSender notificationSender;

    @Test
    void shouldSendEmailNotification() {

        Map<String, Object> params = Map.of(
                "applicantName", "John",
                "applicationReference", "IIT-001"
        );

        when(templateService.renderTemplate(
                "application-received-email.txt", params))
                .thenReturn(
                        "Subject: Application Received - IIT\n"
                        + "Dear John,\n"
                        + "Your application reference is IIT-001."
                );

        String messageId = notificationSender.sendToConsole(
                "student@example.com",
                "EMAIL",
                "application-received",
                params
        );

        assertNotNull(messageId);

        verify(templateService).renderTemplate(
                "application-received-email.txt", params);

        verify(emailAdapter).sendEmail(
                eq("student@example.com"),
                eq("Application Received - IIT"),
                contains("Your application reference is IIT-001.")
        );

        verifyNoInteractions(smsAdapter);

        verify(messageLogService).saveMessageLog(
                eq(messageId),
                eq("student@example.com"),
                eq("EMAIL"),
                eq("application-received"),
                eq("SENT"),
                isNull()
        );
    }

    @Test
    void shouldSendSmsNotification() {

        Map<String, Object> params = Map.of(
                "applicantName", "John",
                "applicationReference", "IIT-001"
        );

        when(templateService.renderTemplate(
                "application-received-sms.txt", params))
                .thenReturn(
                        "Dear John, IIT has received your application. "
                        + "Reference: IIT-001."
                );

        String messageId = notificationSender.sendToConsole(
                "0771234567",
                "SMS",
                "application-received",
                params
        );

        assertNotNull(messageId);

        verify(templateService).renderTemplate(
                "application-received-sms.txt", params);

        verify(smsAdapter).sendSms(
                eq("0771234567"),
                contains("Reference: IIT-001")
        );

        verifyNoInteractions(emailAdapter);

        verify(messageLogService).saveMessageLog(
                eq(messageId),
                eq("0771234567"),
                eq("SMS"),
                eq("application-received"),
                eq("SENT"),
                isNull()
        );
    }

    @Test
    void shouldRejectUnsupportedChannel() {

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationSender.sendToConsole(
                        "student@example.com",
                        "WHATSAPP",
                        "application-received",
                        Map.of()
                )
        );

        verifyNoInteractions(
                emailAdapter,
                smsAdapter,
                templateService,
                messageLogService
        );
    }

    @Test
    void shouldLogFailedEmailDelivery() {

        Map<String, Object> params = Map.of(
                "applicantName", "John",
                "applicationReference", "IIT-001"
        );

        when(templateService.renderTemplate(
                "application-received-email.txt", params))
                .thenReturn(
                        "Subject: Application Received - IIT\n"
                        + "Dear John."
                );

        doThrow(new RuntimeException("Email delivery failed"))
                .when(emailAdapter)
                .sendEmail(
                        eq("student@example.com"),
                        anyString(),
                        anyString()
                );

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> notificationSender.sendToConsole(
                        "student@example.com",
                        "EMAIL",
                        "application-received",
                        params
                )
        );

        assertEquals(
                "Email delivery failed",
                exception.getMessage()
        );

        verify(messageLogService).saveMessageLog(
                anyString(),
                eq("student@example.com"),
                eq("EMAIL"),
                eq("application-received"),
                eq("FAILED"),
                eq("Email delivery failed")
        );
    }

    @Test
    void shouldLogFailedTemplateRendering() {

        Map<String, Object> params = Map.of();

        when(templateService.renderTemplate(
                "application-received-email.txt", params))
                .thenThrow(new IllegalArgumentException(
                        "Missing template parameter: applicantName"
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationSender.sendToConsole(
                        "student@example.com",
                        "EMAIL",
                        "application-received",
                        params
                )
        );

        verifyNoInteractions(emailAdapter, smsAdapter);

        verify(messageLogService).saveMessageLog(
                anyString(),
                eq("student@example.com"),
                eq("EMAIL"),
                eq("application-received"),
                eq("FAILED"),
                contains("Missing template parameter")
        );
    }
}
