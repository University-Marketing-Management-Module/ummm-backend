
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
}
