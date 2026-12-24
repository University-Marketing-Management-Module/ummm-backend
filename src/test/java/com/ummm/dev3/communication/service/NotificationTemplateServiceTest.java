
package com.ummm.dev3.communication.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NotificationTemplateServiceTest {

    private NotificationTemplateService templateService;

    @BeforeEach
    void setUp() {
        templateService = new NotificationTemplateService();
    }

    @Test
    void shouldRenderApplicationReceivedEmailTemplate() {

        Map<String, Object> params = Map.of(
                "applicantName", "John",
                "applicationReference", "IIT-001"
        );

        String result = templateService.renderTemplate(
                "application-received-email.txt",
                params
        );

        assertTrue(result.contains("John"));
        assertTrue(result.contains("IIT-001"));
        assertFalse(result.contains("{{applicantName}}"));
        assertFalse(result.contains("{{applicationReference}}"));
    }

    @Test
    void shouldRenderApplicationReceivedSmsTemplate() {

        Map<String, Object> params = Map.of(
                "applicantName", "John",
                "applicationReference", "IIT-001"
        );

        String result = templateService.renderTemplate(
                "application-received-sms.txt",
                params
        );

        assertTrue(result.contains("John"));
        assertTrue(result.contains("IIT-001"));
    }

    @Test
    void shouldRejectMissingTemplateParameter() {

        Map<String, Object> params = Map.of(
                "applicantName", "John"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> templateService.renderTemplate(
                        "application-received-email.txt",
                        params
                )
        );

        assertTrue(exception.getMessage().contains(
                "applicationReference"));
    }

    @Test
    void shouldRejectInvalidTemplateFilename() {

        assertThrows(
                IllegalArgumentException.class,
                () -> templateService.renderTemplate(
                        "../application-received-email.txt",
                        Map.of()
                )
        );
    }

    @Test
    void shouldRejectNonExistentTemplate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> templateService.renderTemplate(
                        "non-existent-template-email.txt",
                        Map.of()
                )
        );
    }

    @Test
    void shouldRenderOtpEmailTemplate() {

        Map<String, Object> params = Map.of(
                "otp", "123456",
                "purposeText", "start your application",
                "validMinutes", 5
        );

        String result = templateService.renderTemplate(
                "otp-verification-email.txt",
                params
        );

        assertTrue(result.contains("123456"));
        assertTrue(result.contains("start your application"));
        assertTrue(result.contains("5 minutes"));
        assertFalse(result.contains("{{otp}}"));
        assertFalse(result.contains("{{purposeText}}"));
        assertFalse(result.contains("{{validMinutes}}"));
    }

    @Test
    void shouldRenderOtpSmsTemplate() {

        Map<String, Object> params = Map.of(
                "otp", "654321",
                "purposeText", "verify your account",
                "validMinutes", 10
        );

        String result = templateService.renderTemplate(
                "otp-verification-sms.txt",
                params
        );

        assertTrue(result.contains("654321"));
        assertTrue(result.contains("verify your account"));
        assertTrue(result.contains("10 minutes"));
        assertFalse(result.contains("{{otp}}"));
        assertFalse(result.contains("{{purposeText}}"));
        assertFalse(result.contains("{{validMinutes}}"));
    }

    @Test
    void shouldRenderApplicantCredentialsEmailTemplate() {

        Map<String, Object> params = Map.of(
                "name", "John",
                "email", "john@example.com",
                "temporaryPassword", "TempPass123!",
                "loginUrl", "https://example.com/login"
        );

        String result = templateService.renderTemplate(
                "applicant-credentials-email.txt",
                params
        );

        assertTrue(result.contains("John"));
        assertTrue(result.contains("john@example.com"));
        assertTrue(result.contains("TempPass123!"));
        assertTrue(result.contains("https://example.com/login"));

        assertFalse(result.contains("{{name}}"));
        assertFalse(result.contains("{{email}}"));
        assertFalse(result.contains("{{temporaryPassword}}"));
        assertFalse(result.contains("{{loginUrl}}"));
    }
}
