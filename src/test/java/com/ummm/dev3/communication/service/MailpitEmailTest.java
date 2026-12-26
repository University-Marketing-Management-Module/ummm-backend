
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.api.NotificationApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Local integration tests for real email delivery through Mailpit.
 * Uses EmailAdapter and NotificationApi.
 * Supports manual testing of FR-COM-03 and Sprint 3 Task 1.
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "mailpit", matches = "true")
class MailpitEmailTest {

    @Autowired
    private EmailAdapter emailAdapter;

    @Autowired
    private NotificationApi notificationApi;

    /**
     * Tests direct SMTP email delivery through Mailpit.
     */
    @Test
    void shouldSendEmailToMailpit() {

        assertDoesNotThrow(() -> emailAdapter.sendEmail(
                "test@example.com",
                "UMMM Mailpit Test",
                "Hello! This is a test email from the UMMM backend."
        ));
    }

    /**
     * Tests OTP email template rendering and real SMTP delivery.
     */
    @Test
    void shouldSendOtpEmailToMailpit() {

        String messageId = assertDoesNotThrow(() ->
                notificationApi.send(
                        "test@example.com",
                        "EMAIL",
                        "otp-verification",
                        Map.of(
                                "otp", "123456",
                                "purposeText", "start your application",
                                "validMinutes", 5
                        )
                )
        );

        assertNotNull(messageId);
    }
    /**
 * Tests applicant credentials email template rendering and real SMTP delivery.
 */
@Test
void shouldSendApplicantCredentialsEmailToMailpit() {

    String messageId = assertDoesNotThrow(() ->
            notificationApi.send(
                    "test@example.com",
                    "EMAIL",
                    "applicant-credentials",
                    Map.of(
                            "name", "Test Applicant",
                            "email", "test@example.com",
                            "temporaryPassword", "TestPass123!",
                            "loginUrl", "http://localhost:3000/login"
                    )
            )
    );

    assertNotNull(messageId);
}
}
