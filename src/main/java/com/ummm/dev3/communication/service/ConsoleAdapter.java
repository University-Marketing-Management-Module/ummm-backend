
package com.ummm.dev3.communication.service;

import org.springframework.stereotype.Component;

/**
 * Handles console-based notification output.
 * Used as the initial notification delivery adapter.
 */
@Component
public class ConsoleAdapter {

    /**
     * Prints notification details to the application console.
     *
     * @param channel notification channel
     * @param to notification recipient
     * @param message notification content
     */
    public void send(String channel, String to, String message) {

        System.out.println("\n========== NOTIFICATION ==========");
        System.out.println("Channel : " + channel);
        System.out.println("To      : " + to);
        System.out.println("Message : " + message);
        System.out.println("Status  : Console delivery");
        System.out.println("==================================\n");
    }
}
