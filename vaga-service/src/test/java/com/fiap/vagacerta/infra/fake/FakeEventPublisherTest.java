package com.fiap.vagacerta.infra.fake;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class FakeEventPublisherTest {

    @Test
    void publishStoresEvent() {
        FakeEventPublisher publisher = new FakeEventPublisher();
        publisher.publish("event-1", "OFFER_CREATED", "{\"offerId\":\"offer-1\"}");

        assertEquals(1, publisher.count());
        assertTrue(publisher.contains("event-1"));
        var events = publisher.all();
        assertEquals(1, events.size());
        assertEquals("event-1", events.get(0).eventId());
        assertEquals("OFFER_CREATED", events.get(0).eventType());
    }

    @Test
    void publishIsIdempotentByEventId() {
        FakeEventPublisher publisher = new FakeEventPublisher();
        publisher.publish("event-1", "OFFER_CREATED", "{\"offerId\":\"offer-1\"}");
        publisher.publish("event-1", "OFFER_CREATED", "{\"offerId\":\"offer-1\"}");

        assertEquals(1, publisher.count());
    }

    @Test
    void concurrentPublishKeepsEveryUniqueEventInHistory() {
        FakeEventPublisher publisher = new FakeEventPublisher();

        IntStream.range(0, 100).parallel().forEach(index ->
                publisher.publish("event-" + index, "OFFER_CREATED", "payload-" + index));

        assertEquals(100, publisher.count());
        assertEquals(100, publisher.all().size());
    }

    @Test
    void publishWithSameEventIdDoesNotDuplicate() {
        FakeEventPublisher publisher = new FakeEventPublisher();
        publisher.publish("event-1", "TYPE_A", "payload");
        publisher.publish("event-1", "TYPE_B", "payload2");

        assertEquals(1, publisher.count());
        assertEquals("TYPE_A", publisher.all().get(0).eventType());
    }
}