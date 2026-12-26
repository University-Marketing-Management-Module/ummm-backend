
package com.ummm.dev3.communication.service;

import org.springframework.stereotype.Component;

/**
 * Handles console-based notification output without exposing message content.
 * Used by SmsAdapter for simulated SMS delivery.
 * Supports secure notification handling for Sprint 3 Task 1.
 */
@Component
public class ConsoleAdapter {

    /**
     * Prints notification metadata while hiding sensitive message content.
     * Called by SmsAdapter during simulated SMS delivery.
     */
    public void send(String channel, String to, String message) {

        System.out.println("\n========== NOTIFICATION ==========");
        System.out.println("Channel : " + channel);
        System.out.println("To      : " + to);
        System.out.println("Status  : Console delivery");
        System.out.println("Message : [CONTENT HIDDEN]");
        System.out.println("==================================\n");
    }
}
