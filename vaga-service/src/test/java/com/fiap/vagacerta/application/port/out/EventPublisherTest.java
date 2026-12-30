package com.fiap.vagacerta.application.port.out;

import org.junit.jupiter.api.Test;

class EventPublisherTest {

    @Test
    void publishShouldAcceptAnyEventWithoutFailure() {
        EventPublisher publisher = (eventId, eventType, payload) -> {
        };
        publisher.publish("event-1", "OFFER_CREATED", "{\"offerId\":\"offer-1\"}");
    }
}
