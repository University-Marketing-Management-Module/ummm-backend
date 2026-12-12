
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.api.NotificationApi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fake notification sender for tests.
 * Called by test classes instead of real email and SMS adapters.
 * Supports communication testing for COM-01, COM-03 and COM-10.
 */
public class FakeNotificationSender implements NotificationApi {

    private final List<SentNotification> sentNotifications =
            new ArrayList<>();

    /**
     * Records a notification without sending a real email or SMS.
     */
    @Override
    public String send(
            String to,
            String channel,
            String templateCode,
            Map<String, Object> params) {

        String messageId = "FAKE-" + UUID.randomUUID();

        Map<String, Object> safeParams = params == null
                ? Map.of()
                : Collections.unmodifiableMap(new HashMap<>(params));

        SentNotification notification = new SentNotification(
                messageId, to, channel, templateCode, safeParams
        );

        sentNotifications.add(notification);

        return messageId;
    }

    /**
     * Returns all notifications recorded during the test.
     */
    public List<SentNotification> getSentNotifications() {
        return List.copyOf(sentNotifications);
    }

    /**
     * Clears recorded notifications between tests.
     */
    public void clear() {
        sentNotifications.clear();
    }

    /**
     * Represents one notification recorded by this fake sender.
     */
    public record SentNotification(
            String messageId,
            String to,
            String channel,
            String templateCode,
            Map<String, Object> params
    ) {
    }
}
