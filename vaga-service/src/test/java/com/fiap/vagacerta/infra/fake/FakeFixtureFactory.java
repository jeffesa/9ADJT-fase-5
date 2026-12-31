package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.domain.interest.WaitingInterest;
import com.fiap.vagacerta.domain.offer.SlotOffer;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

public final class FakeFixtureFactory {
    public static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    public static final Instant OFFER_EXPIRES_AT = NOW.plusSeconds(300);

    private FakeFixtureFactory() {
    }

    public static Fixture create() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Clock historicalClock = Clock.fixed(NOW.minusSeconds(600), ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Service otherService = new Service("OTHER", "Other");
        Unit unit = new Unit("unit-1", "Unit 1");
        Unit otherUnit = new Unit("unit-2", "Unit 2");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));
        List<Window> otherWindows = List.of(new Window(NOW.plusSeconds(10800), NOW.plusSeconds(14400)));
        Principal operator = new Principal("operator", "operator", unit.unitId(), false, true);
        Principal otherUnitOperator = new Principal("operator-2", "operator-2", otherUnit.unitId(), false, true);
        Principal patient = new Principal("patient-1", "actor-1", unit.unitId(), true, false);
        Principal secondPatient = new Principal("patient-2", "actor-2", unit.unitId(), true, false);

        LiberatedSlot availableSlot = LiberatedSlot.create("fixture-slot", unit, service, windows, clock);
        WaitingInterest waitingInterest = WaitingInterest.create(
                "fixture-interest", patient.patientId(), unit, service, windows, clock);
        WaitingInterest incompatibleInterest = WaitingInterest.create(
                "fixture-incompatible-interest", "patient-incompatible", otherUnit, otherService, windows, clock);

        LiberatedSlot pendingSlot = LiberatedSlot.create("fixture-pending-slot", unit, service, windows, clock);
        WaitingInterest pendingInterest = WaitingInterest.create(
                "fixture-pending-interest", patient.patientId(), unit, service, windows, clock);
        SlotOffer pendingOffer = createPendingOffer(
                "fixture-pending-offer", pendingSlot, pendingInterest, OFFER_EXPIRES_AT, clock);

        LiberatedSlot expiredSlot = LiberatedSlot.create(
                "fixture-expired-slot", unit, service, windows, historicalClock);
        WaitingInterest expiredInterest = WaitingInterest.create(
                "fixture-expired-interest", "patient-expired", unit, service, windows, historicalClock);
        SlotOffer expiredOffer = createPendingOffer(
                "fixture-expired-offer", expiredSlot, expiredInterest, NOW.minusSeconds(60), historicalClock);
        expiredOffer.expire(clock);

        LiberatedSlot acceptedSlot = LiberatedSlot.create("fixture-accepted-slot", unit, service, windows, clock);
        WaitingInterest acceptedInterest = WaitingInterest.create(
                "fixture-accepted-interest", patient.patientId(), unit, service, windows, clock);
        SlotOffer acceptedOffer = createPendingOffer(
                "fixture-accepted-offer", acceptedSlot, acceptedInterest, OFFER_EXPIRES_AT, clock);
        acceptedOffer.accept(clock);
        acceptedSlot.recover(clock);
        acceptedInterest.fulfill(clock);

        LiberatedSlot declinedSlot = LiberatedSlot.create("fixture-declined-slot", unit, service, windows, clock);
        WaitingInterest declinedInterest = WaitingInterest.create(
                "fixture-declined-interest", patient.patientId(), unit, service, windows, clock);
        SlotOffer declinedOffer = createPendingOffer(
                "fixture-declined-offer", declinedSlot, declinedInterest, OFFER_EXPIRES_AT, clock);
        declinedOffer.decline(clock);
        declinedSlot.returnToAvailable(clock);
        declinedInterest.returnToWaiting(clock);

        LiberatedSlot reofferSlot = LiberatedSlot.create("fixture-reoffer-slot", unit, service, windows, clock);
        WaitingInterest reofferDeclinedInterest = WaitingInterest.create(
                "fixture-reoffer-declined-interest", patient.patientId(), unit, service, windows, clock);
        SlotOffer reofferDeclinedOffer = createPendingOffer(
                "fixture-reoffer-declined-offer", reofferSlot, reofferDeclinedInterest, OFFER_EXPIRES_AT, clock);
        reofferDeclinedOffer.decline(clock);
        reofferSlot.returnToAvailable(clock);
        reofferDeclinedInterest.returnToWaiting(clock);
        WaitingInterest reofferInterest = WaitingInterest.create(
                "fixture-reoffer-interest", secondPatient.patientId(), unit, service, windows, clock);
        SlotOffer reofferOffer = createPendingOffer(
                "fixture-reoffer-offer", reofferSlot, reofferInterest, OFFER_EXPIRES_AT, clock);

        return new Fixture(clock, operator, otherUnitOperator, patient, secondPatient, unit, otherUnit,
                service, otherService, windows, otherWindows, availableSlot, waitingInterest,
                incompatibleInterest, pendingSlot, pendingInterest, pendingOffer, expiredSlot, expiredInterest,
                expiredOffer, acceptedSlot, acceptedInterest, acceptedOffer, declinedSlot, declinedInterest,
                declinedOffer, reofferSlot, reofferDeclinedInterest, reofferDeclinedOffer, reofferInterest,
                reofferOffer, effects(pendingOffer, expiredOffer, acceptedOffer, declinedOffer,
                        reofferDeclinedOffer, reofferOffer));
    }

    public static Fixture load(FakePersistence persistence) {
        Objects.requireNonNull(persistence, "persistence cannot be null");
        Fixture fixture = create();
        saveCore(persistence, fixture);
        fixture.effects().stream()
                .filter(effect -> effect.eventType().equals("OFFER_CREATED")
                        && effect.eventId().equals(fixture.expiredOffer().offerId() + ":OFFER_CREATED"))
                .forEach(effect -> persistence.fakeEvents().publish(effect.eventId(), effect.eventType(), effect.payload()));
        fixture.effects().stream()
                .filter(effect -> effect.eventType().equals("OFFER_EXPIRED"))
                .forEach(effect -> persistence.fakeEvents().publish(effect.eventId(), effect.eventType(), effect.payload()));
        fixture.notifications().stream()
                .filter(notification -> notification.notificationId().startsWith(fixture.expiredOffer().offerId() + ":"))
                .forEach(notification -> persistence.fakeNotifications().send(notification.notificationId(), notification.payload()));
        return fixture;
    }

    public static Fixture loadAll(FakePersistence persistence) {
        Objects.requireNonNull(persistence, "persistence cannot be null");
        Fixture fixture = create();
        persistence.fakeSlots().save(fixture.availableSlot());
        persistence.fakeSlots().save(fixture.pendingSlot());
        persistence.fakeSlots().save(fixture.expiredSlot());
        persistence.fakeSlots().save(fixture.acceptedSlot());
        persistence.fakeSlots().save(fixture.declinedSlot());
        persistence.fakeSlots().save(fixture.reofferSlot());
        persistence.fakeInterests().save(fixture.waitingInterest());
        persistence.fakeInterests().save(fixture.incompatibleInterest());
        persistence.fakeInterests().save(fixture.pendingInterest());
        persistence.fakeInterests().save(fixture.expiredInterest());
        persistence.fakeInterests().save(fixture.acceptedInterest());
        persistence.fakeInterests().save(fixture.declinedInterest());
        persistence.fakeInterests().save(fixture.reofferDeclinedInterest());
        persistence.fakeInterests().save(fixture.reofferInterest());
        persistence.fakeOffers().save(fixture.pendingOffer());
        persistence.fakeOffers().save(fixture.expiredOffer());
        persistence.fakeOffers().save(fixture.acceptedOffer());
        persistence.fakeOffers().save(fixture.declinedOffer());
        persistence.fakeOffers().save(fixture.reofferDeclinedOffer());
        persistence.fakeOffers().save(fixture.reofferOffer());
        fixture.effects().forEach(effect -> persistence.fakeEvents().publish(
                effect.eventId(), effect.eventType(), effect.payload()));
        fixture.notifications().forEach(notification -> persistence.fakeNotifications().send(
                notification.notificationId(), notification.payload()));
        return fixture;
    }

    private static void saveCore(FakePersistence persistence, Fixture fixture) {
        persistence.fakeSlots().save(fixture.availableSlot());
        persistence.fakeSlots().save(fixture.expiredSlot());
        persistence.fakeInterests().save(fixture.waitingInterest());
        persistence.fakeInterests().save(fixture.expiredInterest());
        persistence.fakeOffers().save(fixture.expiredOffer());
    }

    private static SlotOffer createPendingOffer(String offerId, LiberatedSlot slot,
                                                WaitingInterest interest, Instant expiresAt, Clock clock) {
        slot.offer(clock);
        interest.offer(clock);
        return SlotOffer.create(offerId, interest.interestId(), slot, expiresAt, clock);
    }

    private static List<Effect> effects(SlotOffer pendingOffer, SlotOffer expiredOffer,
                                        SlotOffer acceptedOffer, SlotOffer declinedOffer,
                                        SlotOffer reofferDeclinedOffer, SlotOffer reofferOffer) {
        return List.of(
                effect(pendingOffer, "OFFER_CREATED"),
                effect(expiredOffer, "OFFER_CREATED"),
                effect(expiredOffer, "OFFER_EXPIRED"),
                effect(acceptedOffer, "OFFER_CREATED"),
                effect(acceptedOffer, "OFFER_ACCEPTED"),
                effect(declinedOffer, "OFFER_CREATED"),
                effect(declinedOffer, "OFFER_DECLINED"),
                effect(reofferDeclinedOffer, "OFFER_CREATED"),
                effect(reofferDeclinedOffer, "OFFER_DECLINED"),
                effect(reofferOffer, "OFFER_CREATED"));
    }

    private static Effect effect(SlotOffer offer, String eventType) {
        return new Effect(offer.offerId() + ":" + eventType, eventType, payload(offer));
    }

    private static String payload(SlotOffer offer) {
        return "{\"offerId\":\"" + offer.offerId() + "\",\"slotId\":\"" + offer.slotId() + "\"}";
    }

    public record Fixture(
            Clock clock,
            Principal operator,
            Principal otherUnitOperator,
            Principal patient,
            Principal secondPatient,
            Unit unit,
            Unit otherUnit,
            Service service,
            Service otherService,
            List<Window> windows,
            List<Window> otherWindows,
            LiberatedSlot availableSlot,
            WaitingInterest waitingInterest,
            WaitingInterest incompatibleInterest,
            LiberatedSlot pendingSlot,
            WaitingInterest pendingInterest,
            SlotOffer pendingOffer,
            LiberatedSlot expiredSlot,
            WaitingInterest expiredInterest,
            SlotOffer expiredOffer,
            LiberatedSlot acceptedSlot,
            WaitingInterest acceptedInterest,
            SlotOffer acceptedOffer,
            LiberatedSlot declinedSlot,
            WaitingInterest declinedInterest,
            SlotOffer declinedOffer,
            LiberatedSlot reofferSlot,
            WaitingInterest reofferDeclinedInterest,
            SlotOffer reofferDeclinedOffer,
            WaitingInterest reofferInterest,
            SlotOffer reofferOffer,
            List<Effect> effects
    ) {
        public List<Notification> notifications() {
            return effects.stream()
                    .map(effect -> new Notification(effect.eventId(), effect.payload()))
                    .toList();
        }
    }

    public record Effect(String eventId, String eventType, String payload) {
    }

    public record Notification(String notificationId, String payload) {
    }
}
