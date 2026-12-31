package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.in.AcceptOfferInPort;
import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.CreateSlotInPort;
import com.fiap.vagacerta.application.port.in.DeclareInterestInPort;
import com.fiap.vagacerta.application.port.in.ExpireOffersBatchInPort;
import com.fiap.vagacerta.application.port.in.OfferNextInPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.in.QueryMetricsInPort;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FakeLocalServiceCompositionTest {

    @Test
    void compositionRunsCreateOfferAcceptExpirationReofferAndMetrics() {
        FakeFixtureFactory.Fixture fixture = FakeFixtureFactory.create();
        FakePersistence persistence = new FakePersistence();
        AtomicReference<Principal> currentPrincipal = new AtomicReference<>(fixture.operator());
        AuthenticationPort authentication = currentPrincipal::get;
        FakeLocalServiceComposition composition = new FakeLocalServiceComposition(
                persistence, fixture.clock(), authentication);

        CreateSlotInPort createSlot = composition.createSlot();
        createSlot.execute(new CreateSlotInPort.CreateSlotCommand(
                "composition-slot", fixture.unit(), fixture.service(), fixture.windows()));

        currentPrincipal.set(fixture.patient());
        DeclareInterestInPort declareInterest = composition.declareInterest();
        declareInterest.execute(new DeclareInterestInPort.DeclareInterestCommand(
                "composition-interest", fixture.unit(), fixture.service(), fixture.windows()));

        currentPrincipal.set(fixture.operator());
        OfferNextInPort offerNext = composition.offerNext();
        var acceptedOffer = offerNext.execute(
                new OfferNextInPort.OfferNextCommand(
                        "composition-slot", FakeFixtureFactory.OFFER_EXPIRES_AT));
        currentPrincipal.set(fixture.patient());
        assertEquals("ACCEPTED", composition.acceptOffer().execute(
                new AcceptOfferInPort.AcceptOfferCommand(acceptedOffer.offerId())).state());

        Unit unit = fixture.unit();
        Service service = fixture.service();
        currentPrincipal.set(fixture.operator());
        createSlot.execute(new CreateSlotInPort.CreateSlotCommand(
                "expiring-slot", unit, service, fixture.windows()));
        Principal secondPatient = new Principal("patient-2", "actor-2", unit.unitId(), true, false);
        Principal thirdPatient = new Principal("patient-3", "actor-3", unit.unitId(), true, false);
        DeclareInterestInPort secondInterest = composition.declareInterest();
        currentPrincipal.set(secondPatient);
        secondInterest.execute(new DeclareInterestInPort.DeclareInterestCommand(
                "expiring-interest-1", unit, service, fixture.windows()));
        currentPrincipal.set(thirdPatient);
        secondInterest.execute(new DeclareInterestInPort.DeclareInterestCommand(
                "expiring-interest-2", unit, service, fixture.windows()));

        currentPrincipal.set(fixture.operator());
        var expiringOffer = offerNext.execute(
                new OfferNextInPort.OfferNextCommand(
                        "expiring-slot", fixture.clock().instant().plusSeconds(60)));
        assertEquals("PENDING", expiringOffer.state());

        Clock laterClock = Clock.fixed(FakeFixtureFactory.NOW.plusSeconds(120), ZoneOffset.UTC);
        FakeLocalServiceComposition laterComposition = new FakeLocalServiceComposition(
                persistence, laterClock, authentication);
        var expirationOutput = laterComposition.expireOffersBatch().execute(
                new ExpireOffersBatchInPort.ExpireOffersBatchCommand(100));
        assertEquals(1, expirationOutput.processed());

        var reofferedOffer = persistence.fakeOffers().findBySlot("expiring-slot").stream()
                .filter(offer -> offer.isPending())
                .findFirst()
                .orElseThrow();
        assertTrue(reofferedOffer.isStillValidAt(laterClock.instant()));
        currentPrincipal.set(thirdPatient);
        assertEquals("ACCEPTED", laterComposition.acceptOffer().execute(
                new AcceptOfferInPort.AcceptOfferCommand(reofferedOffer.offerId())).state());

        currentPrincipal.set(fixture.operator());
        QueryMetricsInPort.QueryMetricsOutput metrics = laterComposition.queryMetrics().execute(
                new QueryMetricsInPort.QueryMetricsCommand(
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2026-01-01T23:59:59Z")));
        assertEquals(2, metrics.liberatedSlotsCount());
        assertEquals(2, metrics.recoveredSlotsCount());
        assertEquals(1.0, metrics.rate());
        assertEquals(List.of(
                        "OFFER_CREATED", "OFFER_ACCEPTED", "OFFER_CREATED",
                        "OFFER_EXPIRED", "OFFER_CREATED", "OFFER_ACCEPTED"),
                persistence.fakeEvents().all().stream()
                        .map(FakeEventPublisher.PublishedEvent::eventType)
                        .toList());
        assertEquals(6, persistence.fakeEvents().count());
        assertEquals(6, persistence.fakeNotifications().count());
        assertEquals(6, persistence.fakeNotifications().all().stream()
                .map(FakeNotificationSender.SentNotification::notificationId)
                .distinct()
                .count());
    }

    @Test
    void compositionRunsDeclineReofferAuthorizationIdempotencyAndReset() {
        FakeFixtureFactory.Fixture fixture = FakeFixtureFactory.create();
        FakePersistence persistence = new FakePersistence();
        AtomicReference<Principal> currentPrincipal = new AtomicReference<>(fixture.operator());
        FakeLocalServiceComposition composition = new FakeLocalServiceComposition(
                persistence, fixture.clock(), currentPrincipal::get);

        composition.createSlot().execute(new CreateSlotInPort.CreateSlotCommand(
                "decline-slot", fixture.unit(), fixture.service(), fixture.windows()));
        currentPrincipal.set(fixture.patient());
        composition.declareInterest().execute(new DeclareInterestInPort.DeclareInterestCommand(
                "decline-interest", fixture.unit(), fixture.service(), fixture.windows()));
        currentPrincipal.set(fixture.secondPatient());
        composition.declareInterest().execute(new DeclareInterestInPort.DeclareInterestCommand(
                "reoffer-interest", fixture.unit(), fixture.service(), fixture.windows()));

        currentPrincipal.set(fixture.operator());
        var firstOffer = composition.offerNext().execute(new OfferNextInPort.OfferNextCommand(
                "decline-slot", FakeFixtureFactory.OFFER_EXPIRES_AT));
        assertEquals(firstOffer.offerId(), composition.offerNext().execute(new OfferNextInPort.OfferNextCommand(
                "decline-slot", FakeFixtureFactory.OFFER_EXPIRES_AT)).offerId());

        currentPrincipal.set(fixture.patient());
        assertEquals("DECLINED", composition.declineOffer().execute(
                new com.fiap.vagacerta.application.port.in.DeclineOfferInPort.DeclineOfferCommand(
                        firstOffer.offerId())).state());

        currentPrincipal.set(fixture.operator());
        var reoffer = composition.reoffer().execute(
                new com.fiap.vagacerta.application.port.in.ReofferInPort.ReofferCommand("decline-slot"));
        assertEquals("PENDING", reoffer.state());
        String reofferOfferId = persistence.fakeOffers().findPendingBySlot("decline-slot").orElseThrow().offerId();
        assertNotEquals(firstOffer.offerId(), reofferOfferId);

        currentPrincipal.set(fixture.secondPatient());
        assertEquals("ACCEPTED", composition.acceptOffer().execute(
                new AcceptOfferInPort.AcceptOfferCommand(reofferOfferId)).state());
        assertEquals("ACCEPTED", composition.acceptOffer().execute(
                new AcceptOfferInPort.AcceptOfferCommand(
                        persistence.fakeOffers().findBySlot("decline-slot").stream()
                                .filter(offer -> offer.isAccepted()).findFirst().orElseThrow().offerId())).state());

        currentPrincipal.set(fixture.otherUnitOperator());
        assertThrows(IllegalStateException.class, () -> composition.createSlot().execute(
                new CreateSlotInPort.CreateSlotCommand(
                        "unauthorized-slot", fixture.unit(), fixture.service(), fixture.windows())));

        persistence.reset();
        assertEquals(0, persistence.fakeSlots().count());
        assertEquals(0, persistence.fakeOffers().findBySlot("decline-slot").size());
        assertEquals(0, persistence.fakeEvents().count());
        assertEquals(0, persistence.fakeNotifications().count());
        assertTrue(persistence.fakeOffers().findById(firstOffer.offerId()).isEmpty());
    }
}
