
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.config.NotificationProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Handles actual email notification delivery through SMTP.
 * Called by NotificationSender.
 * Supports counsellor, OTP and applicant credential emails.
 * Covers FR-COM-03 and Sprint 3 Task 1.
 */
@Component
public class EmailAdapter {

    private final JavaMailSender javaMailSender;
    private final NotificationProperties notificationProperties;

    public EmailAdapter(
            JavaMailSender javaMailSender,
            NotificationProperties notificationProperties) {

        this.javaMailSender = javaMailSender;
        this.notificationProperties = notificationProperties;
    }

    /**
     * Sends a plain-text email through the configured SMTP server.
     * Called by NotificationSender after rendering the email template.
     */
    public void sendEmail(String to, String subject, String message) {

        NotificationProperties.Email email =
                notificationProperties.getEmail();

        SimpleMailMessage mailMessage = new SimpleMailMessage();

        mailMessage.setFrom(email.getFrom());
        mailMessage.setTo(to);
        mailMessage.setSubject(subject);
        mailMessage.setText(message);

        javaMailSender.send(mailMessage);
    }
}
