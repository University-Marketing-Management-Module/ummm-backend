
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.config.NotificationProperties;
import org.springframework.stereotype.Component;

/**
 * Handles SMS notification delivery.
 * Uses configured SMS settings and ConsoleAdapter
 * for initial console-based simulation.
 */
@Component
public class SmsAdapter {

    private final ConsoleAdapter consoleAdapter;
    private final NotificationProperties notificationProperties;

    public SmsAdapter(
            ConsoleAdapter consoleAdapter,
            NotificationProperties notificationProperties) {

        this.consoleAdapter = consoleAdapter;
        this.notificationProperties = notificationProperties;
    }

    /**
     * Simulates sending an SMS notification.
     */
    public void sendSms(String phoneNumber, String message) {

        NotificationProperties.Sms sms =
                notificationProperties.getSms();

        consoleAdapter.send(
                "SMS",
                phoneNumber,
                "SMS API URL: " + sms.getApiUrl()
                        + "\nAPI Key configured: "
                        + (sms.getApiKey() != null
                           && !sms.getApiKey().isBlank())
                        + "\n" + message
        );
    }
}
