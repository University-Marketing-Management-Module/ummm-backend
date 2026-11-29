
package com.ummm.dev3.communication.service;

import org.springframework.stereotype.Component;

/**
 * Handles SMS notification delivery.
 * Called by NotificationSender.
 * Covers SMS notification requirements.
 */
@Component
public class SmsAdapter {

    public void sendSms(String phoneNumber, String message) {

        System.out.println("\n========== SMS ===========");
        System.out.println("To      : " + phoneNumber);
        System.out.println("Message : " + message);
        System.out.println("Status  : Console simulation");
        System.out.println("===========================\n");
    }
}
