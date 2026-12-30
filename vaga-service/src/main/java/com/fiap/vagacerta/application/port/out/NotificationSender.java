package com.fiap.vagacerta.application.port.out;

public interface NotificationSender {

    void send(String notificationId, String payload);
}
