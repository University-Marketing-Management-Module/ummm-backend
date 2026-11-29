
package com.ummm.dev3.communication.service;

import org.springframework.stereotype.Component;

/**
 * Handles email notification delivery.
 * Called by NotificationSender.
 * Covers COM-01, COM-03 and other email notification requirements.
 */
@Component
public class EmailAdapter {

    public void sendEmail(String to, String subject, String message) {

        System.out.println("\n========== EMAIL ==========");
        System.out.println("To      : " + to);
        System.out.println("Subject : " + subject);
        System.out.println("Message : " + message);
        System.out.println("Status  : Console simulation");
        System.out.println("===========================\n");
    }
}
