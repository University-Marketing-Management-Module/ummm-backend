
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.api.NotificationApi;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Implements the NotificationApi contract.
 * Called by other modules through NotificationApi.
 * Covers communication notification requirements.
 */
@Service
public class NotificationApiImpl implements NotificationApi {

    private final NotificationSender notificationSender;

    public NotificationApiImpl(NotificationSender notificationSender) {
        this.notificationSender = notificationSender;
    }

    @Override
    public String send(String to, String channel, String templateCode,
                       Map<String, Object> params) {

        return notificationSender.sendToConsole(
                to, channel, templateCode, params);
    }
}
