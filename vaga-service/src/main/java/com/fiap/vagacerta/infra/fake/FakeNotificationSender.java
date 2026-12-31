package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.NotificationSender;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class FakeNotificationSender implements NotificationSender {

    private final Map<String, SentNotification> notifications = new ConcurrentHashMap<>();
    private final List<SentNotification> allNotifications = new ArrayList<>();

    @Override
    public void send(String notificationId, String payload) {
        synchronized (allNotifications) {
            SentNotification notification = new SentNotification(notificationId, payload);
            SentNotification previous = notifications.putIfAbsent(notificationId, notification);
            if (previous == null) {
                allNotifications.add(notification);
            }
        }
    }

    public List<SentNotification> all() {
        synchronized (allNotifications) {
            return List.copyOf(allNotifications);
        }
    }

    public boolean contains(String notificationId) {
        return notifications.containsKey(notificationId);
    }

    public int count() {
        return notifications.size();
    }

    public static final class SentNotification {
        private final String notificationId;
        private final String payload;

        public SentNotification(String notificationId, String payload) {
            this.notificationId = notificationId;
            this.payload = payload;
        }

        public String notificationId() { return notificationId; }
        public String payload() { return payload; }
    }
}