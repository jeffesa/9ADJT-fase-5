package com.fiap.vagacerta.application.port.out;

public interface EventPublisher {

    void publish(String eventId, String eventType, String payload);
}
