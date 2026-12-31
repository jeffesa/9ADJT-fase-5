package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.EventPublisher;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class FakeEventPublisher implements EventPublisher {

    private final Map<String, PublishedEvent> events = new ConcurrentHashMap<>();
    private final List<PublishedEvent> allEvents = new ArrayList<>();

    @Override
    public void publish(String eventId, String eventType, String payload) {
        synchronized (allEvents) {
            PublishedEvent event = new PublishedEvent(eventId, eventType, payload);
            PublishedEvent previous = events.putIfAbsent(eventId, event);
            if (previous == null) {
                allEvents.add(event);
            }
        }
    }

    public List<PublishedEvent> all() {
        synchronized (allEvents) {
            return List.copyOf(allEvents);
        }
    }

    public boolean contains(String eventId) {
        return events.containsKey(eventId);
    }

    public int count() {
        return events.size();
    }

    public static final class PublishedEvent {
        private final String eventId;
        private final String eventType;
        private final String payload;

        public PublishedEvent(String eventId, String eventType, String payload) {
            this.eventId = eventId;
            this.eventType = eventType;
            this.payload = payload;
        }

        public String eventId() { return eventId; }
        public String eventType() { return eventType; }
        public String payload() { return payload; }
    }
}