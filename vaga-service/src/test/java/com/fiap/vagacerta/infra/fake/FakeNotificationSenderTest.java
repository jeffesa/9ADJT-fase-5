package com.fiap.vagacerta.infra.fake;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class FakeNotificationSenderTest {

    @Test
    void sendStoresNotification() {
        FakeNotificationSender sender = new FakeNotificationSender();
        sender.send("notification-1", "{\"offerId\":\"offer-1\"}");

        assertEquals(1, sender.count());
        assertTrue(sender.contains("notification-1"));
        var notifications = sender.all();
        assertEquals(1, notifications.size());
        assertEquals("notification-1", notifications.get(0).notificationId());
    }

    @Test
    void sendIsIdempotentByNotificationId() {
        FakeNotificationSender sender = new FakeNotificationSender();
        sender.send("notification-1", "{\"offerId\":\"offer-1\"}");
        sender.send("notification-1", "{\"offerId\":\"offer-1\"}");

        assertEquals(1, sender.count());
    }

    @Test
    void sendWithSameNotificationIdDoesNotDuplicate() {
        FakeNotificationSender sender = new FakeNotificationSender();
        sender.send("notification-1", "payload1");
        sender.send("notification-1", "payload2");

        assertEquals(1, sender.count());
        assertEquals("payload1", sender.all().get(0).payload());
    }

    @Test
    void concurrentSendKeepsEveryUniqueNotificationInHistory() {
        FakeNotificationSender sender = new FakeNotificationSender();

        IntStream.range(0, 100).parallel().forEach(index ->
                sender.send("notification-" + index, "payload-" + index));

        assertEquals(100, sender.count());
        assertEquals(100, sender.all().size());
    }
}
