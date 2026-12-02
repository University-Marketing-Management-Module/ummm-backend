
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.dev3.communication.entity.MessageLog;
import com.ummm.dev3.communication.repository.MessageLogRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class NotificationLoggingIntegrationTest {

    @Autowired
    private NotificationApi notificationApi;

    @Autowired
    private MessageLogRepository messageLogRepository;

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
