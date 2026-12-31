package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.AtomicOperation;
import com.fiap.vagacerta.application.port.out.EventPublisher;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.application.port.out.MetricsGateway;
import com.fiap.vagacerta.application.port.out.NotificationSender;
import com.fiap.vagacerta.application.port.out.OfferGateway;
import com.fiap.vagacerta.application.port.out.SlotGateway;

/**
 * Composes every fake gateway into a single in-memory persistence runtime.
 * A new instance reproduces a process restart: state starts empty and
 * fixtures can be loaded deterministically with a fixed Clock.
 */
public final class FakePersistence {

    private FakeSlotGateway slots;
    private FakeInterestGateway interests;
    private FakeOfferGateway offers;
    private FakeMetricsGateway metrics;
    private FakeEventPublisher events;
    private FakeNotificationSender notifications;
    private SynchronizedAtomicOperation atomicOperation;

    public FakePersistence() {
        this.slots = new FakeSlotGateway();
        this.interests = new FakeInterestGateway();
        this.offers = new FakeOfferGateway();
        this.metrics = new FakeMetricsGateway(slots);
        this.events = new FakeEventPublisher();
        this.notifications = new FakeNotificationSender();
        this.atomicOperation = new SynchronizedAtomicOperation();
    }

    public SlotGateway slotGateway() {
        return slots;
    }


    public InterestGateway interestGateway() {
        return interests;
    }

    public OfferGateway offerGateway() {
        return offers;
    }

    public MetricsGateway metricsGateway() {
        return metrics;
    }

    public EventPublisher eventPublisher() {
        return events;
    }

    public NotificationSender notificationSender() {
        return notifications;
    }

    public AtomicOperation atomicOperation() {
        return atomicOperation;
    }

    public FakeSlotGateway fakeSlots() {
        return slots;
    }

    public FakeInterestGateway fakeInterests() {
        return interests;
    }

    public FakeOfferGateway fakeOffers() {
        return offers;
    }

    public FakeEventPublisher fakeEvents() {
        return events;
    }

    public FakeNotificationSender fakeNotifications() {
        return notifications;
    }

    public void reset() {
        slots = new FakeSlotGateway();
        interests = new FakeInterestGateway();
        offers = new FakeOfferGateway();
        metrics = new FakeMetricsGateway(slots);
        events = new FakeEventPublisher();
        notifications = new FakeNotificationSender();
        atomicOperation = new SynchronizedAtomicOperation();
    }
}