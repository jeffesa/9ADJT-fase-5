package com.fiap.vagacerta.application.port.out;

import org.junit.jupiter.api.Test;

class NotificationSenderTest {

    @Test
    void sendShouldAcceptAnyNotificationWithoutFailure() {
        NotificationSender sender = (notificationId, payload) -> {
        };
        sender.send("notify-1", "{\"message\":\"offer created\"}");
    }
}
