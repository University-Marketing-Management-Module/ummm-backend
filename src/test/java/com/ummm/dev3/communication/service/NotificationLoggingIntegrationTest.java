
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.dev3.communication.entity.MessageLog;
import com.ummm.dev3.communication.repository.MessageLogRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

/**
 * Integration test for notification delivery and database logging.
 * Tests NotificationApi, EmailAdapter and MessageLogRepository.
 * Covers notification logging and email delivery integration.
 */
@SpringBootTest
class NotificationLoggingIntegrationTest {

    @Autowired
    private NotificationApi notificationApi;

    @Autowired
    private MessageLogRepository messageLogRepository;

    @MockBean
    private JavaMailSender javaMailSender;

    /**
     * Verifies that an email notification is sent and its metadata is saved.
     */
    @Test
    void shouldSaveNotificationToDatabase() {

        String messageId = notificationApi.send(
                "sprint1-test@example.com",
                "EMAIL",
                "application-received",
                Map.of(
                        "applicantName", "Sprint 1 Test",
                        "applicationReference", "IIT-TEST-001"
                )
        );

        assertNotNull(messageId);

        verify(javaMailSender).send(any(SimpleMailMessage.class));

        MessageLog savedLog = messageLogRepository.findAll()
                .stream()
                .filter(log -> log.getMessageId().equals(messageId))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Notification was not saved in the database"));

        assertEquals(
                "sprint1-test@example.com",
                savedLog.getRecipient()
        );

        assertEquals("EMAIL", savedLog.getChannel());

        assertEquals(
                "application-received",
                savedLog.getTemplateCode()
        );

        assertEquals("SENT", savedLog.getStatus());

        assertNotNull(savedLog.getCreatedAt());
        assertNotNull(savedLog.getSentAt());
    }
}