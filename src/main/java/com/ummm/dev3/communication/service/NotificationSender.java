
package com.ummm.dev3.communication.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class NotificationSender {

    private final EmailAdapter emailAdapter;
    private final SmsAdapter smsAdapter;
    private final MessageLogService messageLogService;
    private final NotificationTemplateService templateService;

    public NotificationSender(
            EmailAdapter emailAdapter,
            SmsAdapter smsAdapter,
            MessageLogService messageLogService,
            NotificationTemplateService templateService) {

        this.emailAdapter = emailAdapter;
        this.smsAdapter = smsAdapter;
        this.messageLogService = messageLogService;
        this.templateService = templateService;
    }

    public String sendToConsole(
            String to,
            String channel,
            String templateCode,
            Map<String, Object> params) {

        String messageId = "MSG-" + UUID.randomUUID();

        if (!"EMAIL".equalsIgnoreCase(channel)
                && !"SMS".equalsIgnoreCase(channel)) {
            throw new IllegalArgumentException(
                    "Unsupported notification channel: " + channel);
        }

        try {
            // Select the correct template for the channel.
            String templateFile = templateCode + "-"
                    + channel.toLowerCase() + ".txt";

            // Load the template and replace its placeholders.
            String renderedMessage =
                    templateService.renderTemplate(
                            templateFile, params);

            if ("EMAIL".equalsIgnoreCase(channel)) {

                String subject = "IIT Notification";

                String body = renderedMessage;

                // Extract the subject from the email template.
                if (renderedMessage.startsWith("Subject: ")) {
                    int newline = renderedMessage.indexOf('\n');

                    if (newline != -1) {
                        subject = renderedMessage.substring(
                                9, newline).trim();

                        body = renderedMessage.substring(
                                newline + 1).trim();
                    }
                }

                emailAdapter.sendEmail(to, subject, body);

            } else {
                smsAdapter.sendSms(to, renderedMessage);
            }

            messageLogService.saveMessageLog(
                    messageId, to, channel, templateCode,
                    "SENT", null);

            return messageId;

        }   catch (RuntimeException exception) {

            messageLogService.saveMessageLog(
                    messageId, to, channel, templateCode,
                    "FAILED", "Notification delivery failed");

            throw exception;
        }
    }
}
