package com.ummm.dev3.communication.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class NotificationSender {

    private final EmailAdapter emailAdapter;
    private final SmsAdapter smsAdapter;
    private final MessageLogService messageLogService;

    public NotificationSender(
            EmailAdapter emailAdapter,
            SmsAdapter smsAdapter,
            MessageLogService messageLogService) {

        this.emailAdapter = emailAdapter;
        this.smsAdapter = smsAdapter;
        this.messageLogService = messageLogService;
    }

    public String sendToConsole(
            String to,
            String channel,
            String templateCode,
            Map<String, Object> params) {

        String messageId = "MSG-" + UUID.randomUUID();
        String message = "Template: " + templateCode
                + ", Parameters: " + params;

        if (!"EMAIL".equalsIgnoreCase(channel)
                && !"SMS".equalsIgnoreCase(channel)) {
            throw new IllegalArgumentException(
                    "Unsupported notification channel: " + channel);
}

        try {
            if ("EMAIL".equalsIgnoreCase(channel)) {
                emailAdapter.sendEmail(to, templateCode, message);
            } else {
                smsAdapter.sendSms(to, message);
            }

            messageLogService.saveMessageLog(
                    messageId, to, channel, templateCode,
                    "SENT", null);

            return messageId;

        } catch (RuntimeException exception) {

            messageLogService.saveMessageLog(
                    messageId, to, channel, templateCode,
                    "FAILED", exception.getMessage());

            throw exception;
        }
    }
}