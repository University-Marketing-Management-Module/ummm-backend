
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.config.NotificationProperties;
import org.springframework.stereotype.Component;

/**
 * Handles email notification delivery.
 * Uses configured email settings and ConsoleAdapter
 * for initial console-based simulation.
 */
@Component
public class EmailAdapter {

    private final ConsoleAdapter consoleAdapter;
    private final NotificationProperties notificationProperties;

    public EmailAdapter(
            ConsoleAdapter consoleAdapter,
            NotificationProperties notificationProperties) {

        this.consoleAdapter = consoleAdapter;
        this.notificationProperties = notificationProperties;
    }

    /**
     * Simulates sending an email notification.
     */
    public void sendEmail(String to, String subject, String message) {

        NotificationProperties.Email email =
                notificationProperties.getEmail();

        consoleAdapter.send(
                "EMAIL",
                to,
                "From: " + email.getFrom()
                        + "\nSubject: " + subject
                        + "\nSMTP Host: " + email.getHost()
                        + "\nSMTP Port: " + email.getPort()
                        + "\n" + message
        );
    }
}
