package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.in.CreateSlotInPort;
import com.fiap.vagacerta.application.port.in.DeclareInterestInPort;
import com.fiap.vagacerta.application.port.in.OfferNextInPort;
import com.fiap.vagacerta.application.port.in.AcceptOfferInPort;
import com.fiap.vagacerta.application.port.in.DeclineOfferInPort;
import com.fiap.vagacerta.application.port.in.ReofferInPort;
import com.fiap.vagacerta.application.port.in.QueryMetricsInPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.usecase.AcceptOfferUseCase;
import com.fiap.vagacerta.application.usecase.CreateSlotUseCase;
import com.fiap.vagacerta.application.usecase.DeclareInterestUseCase;
import com.fiap.vagacerta.application.usecase.DeclineOfferUseCase;
import com.fiap.vagacerta.application.usecase.OfferNextUseCase;
import com.fiap.vagacerta.application.usecase.QueryMetricsUseCase;
import com.fiap.vagacerta.application.usecase.ReofferUseCase;
import com.fiap.vagacerta.domain.offer.SlotOffer;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class FakePersistenceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant EXPIRES_AT = NOW.plusSeconds(300);

    @Test
    void resetSimulatesProcessRestart() {
        FakePersistence fp = new FakePersistence();
        FakeFixtureFactory.Fixture fixture = FakeFixtureFactory.load(fp);

        assertEquals(2, fp.fakeSlots().count());
        assertTrue(fp.fakeSlots().findById(fixture.availableSlot().slotId()).isPresent());
        assertEquals(2, fp.fakeInterests().findById(fixture.waitingInterest().interestId()).stream().count()
                + fp.fakeInterests().findById(fixture.expiredInterest().interestId()).stream().count());
        assertEquals(2, fp.fakeEvents().count());
        assertEquals(2, fp.fakeNotifications().count());

        fp.reset();

        assertEquals(0, fp.fakeSlots().count());
        assertFalse(fp.fakeSlots().findById(fixture.availableSlot().slotId()).isPresent());
        assertEquals(0, fp.fakeEvents().count());
        assertEquals(0, fp.fakeNotifications().count());
    }

    @Test
    void fixtureLoadsAllPersistenceScenarios() {
        FakePersistence persistence = new FakePersistence();
        FakeFixtureFactory.Fixture fixture = FakeFixtureFactory.loadAll(persistence);
        assertEquals(6, persistence.fakeSlots().count());
        assertEquals(8, persistence.fakeInterests().count());
        assertEquals(6, persistence.fakeOffers().findBySlot(fixture.reofferSlot().slotId()).size()
                + persistence.fakeOffers().findBySlot(fixture.pendingSlot().slotId()).size()
                + persistence.fakeOffers().findBySlot(fixture.expiredSlot().slotId()).size()
                + persistence.fakeOffers().findBySlot(fixture.acceptedSlot().slotId()).size()
                + persistence.fakeOffers().findBySlot(fixture.declinedSlot().slotId()).size());
        assertEquals(fixture.effects().size(), persistence.fakeEvents().count());
        assertEquals(fixture.notifications().size(), persistence.fakeNotifications().count());
        assertEquals(fixture.effects().size(), fixture.effects().stream()
                .map(FakeFixtureFactory.Effect::eventId).distinct().count());
    }

    @Test
    void fullFlowCreateSlotDeclareInterestOfferNextAccept() {
        FakeFixtureFactory.Fixture fixture = FakeFixtureFactory.create();
        FakePersistence fp = new FakePersistence();
        Clock clock = fixture.clock();
        Service service = fixture.service();
        Unit unit = fixture.unit();
        List<Window> windows = fixture.windows();

        CreateSlotInPort createSlot = new CreateSlotUseCase(clock, fp.fakeSlots(), fixture::operator);
        DeclareInterestInPort declareInterest = new DeclareInterestUseCase(clock, fp.fakeInterests(), fixture::patient);
        OfferNextInPort offerNext = new OfferNextUseCase(matchingService(fp, clock), fixture::operator);
        AcceptOfferInPort acceptOffer = new AcceptOfferUseCase(matchingService(fp, clock), fixture::patient);

        // Create slot
        CreateSlotInPort.CreateSlotOutput slotOut = createSlot.execute(new CreateSlotInPort.CreateSlotCommand("slot-1", unit, service, windows));
        assertEquals("AVAILABLE", slotOut.state());

        // Declare interest
        DeclareInterestInPort.DeclareInterestOutput interestOut = declareInterest.execute(new DeclareInterestInPort.DeclareInterestCommand("interest-1", unit, service, windows));
        assertEquals("WAITING", interestOut.state());

        // Offer next
        OfferNextInPort.OfferNextOutput offerOut = offerNext.execute(new OfferNextInPort.OfferNextCommand("slot-1", EXPIRES_AT));
        assertEquals("PENDING", offerOut.state());

        // Accept offer
        AcceptOfferInPort.AcceptOfferOutput acceptOut = acceptOffer.execute(new AcceptOfferInPort.AcceptOfferCommand(offerOut.offerId()));
        assertEquals("ACCEPTED", acceptOut.state());

        // Verify final state
        assertEquals("RECOVERED", fp.fakeSlots().findById("slot-1").get().state().name());
    }

    @Test
    void fullFlowWithReofferAfterDecline() {
        FakeFixtureFactory.Fixture fixture = FakeFixtureFactory.create();
        FakePersistence fp = new FakePersistence();
        Clock clock = fixture.clock();
        Service service = fixture.service();
        Unit unit = fixture.unit();
        List<Window> windows = fixture.windows();

        CreateSlotInPort createSlot = new CreateSlotUseCase(clock, fp.fakeSlots(), fixture::operator);
        DeclareInterestInPort declareInterest1 = new DeclareInterestUseCase(clock, fp.fakeInterests(), fixture::patient);
        DeclareInterestInPort declareInterest2 = new DeclareInterestUseCase(clock, fp.fakeInterests(), fixture::secondPatient);
        OfferNextInPort offerNext = new OfferNextUseCase(matchingService(fp, clock), fixture::operator);
        DeclineOfferInPort declineOffer = new DeclineOfferUseCase(matchingService(fp, clock), fixture::patient);
        ReofferInPort reoffer = new ReofferUseCase(clock, matchingService(fp, clock), fixture::operator);
        AcceptOfferInPort acceptOffer = new AcceptOfferUseCase(matchingService(fp, clock), fixture::secondPatient);

        createSlot.execute(new CreateSlotInPort.CreateSlotCommand("slot-1", unit, service, windows));
        declareInterest1.execute(new DeclareInterestInPort.DeclareInterestCommand("interest-1", unit, service, windows));
        declareInterest2.execute(new DeclareInterestInPort.DeclareInterestCommand("interest-2", unit, service, windows));

        OfferNextInPort.OfferNextOutput offerOut = offerNext.execute(new OfferNextInPort.OfferNextCommand("slot-1", EXPIRES_AT));
        String firstOfferId = offerOut.offerId();
        assertEquals("PENDING", offerOut.state());

        // First patient declines
        DeclineOfferInPort.DeclineOfferOutput declineOut = declineOffer.execute(new DeclineOfferInPort.DeclineOfferCommand(firstOfferId));
        assertEquals("DECLINED", declineOut.state());

        // Reoffer creates a new PENDING offer
        ReofferInPort.ReofferOutput reofferOut = reoffer.execute(new ReofferInPort.ReofferCommand("slot-1"));
        assertEquals("PENDING", reofferOut.state()); // New offer is PENDING

        // Offer next again
        OfferNextInPort.OfferNextOutput secondOfferOut = offerNext.execute(new OfferNextInPort.OfferNextCommand("slot-1", EXPIRES_AT));
        String secondOfferId = secondOfferOut.offerId();
        assertNotEquals(firstOfferId, secondOfferId);

        // Second patient accepts
        AcceptOfferInPort.AcceptOfferOutput acceptOut = acceptOffer.execute(new AcceptOfferInPort.AcceptOfferCommand(secondOfferId));
        assertEquals("ACCEPTED", acceptOut.state());
    }

    @Test
    void concurrentOfferNextDoesNotDuplicate() throws InterruptedException {
        FakePersistence fp = new FakePersistence();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        CreateSlotInPort createSlot = new CreateSlotUseCase(clock, fp.fakeSlots(), () -> new Principal("operator", "operator", "unit-1", false, true));
        DeclareInterestInPort declareInterest = new DeclareInterestUseCase(clock, fp.fakeInterests(), () -> new Principal("patient-1", "actor-1", "unit-1", true, false));

        createSlot.execute(new CreateSlotInPort.CreateSlotCommand("slot-1", unit, service, windows));
        declareInterest.execute(new DeclareInterestInPort.DeclareInterestCommand("interest-1", unit, service, windows));

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(10);
        AtomicInteger successCount = new AtomicInteger();

        for (int i = 0; i < 10; i++) {
            executor.submit(() -> {
                try {
                    OfferNextInPort offerNext = new OfferNextUseCase(matchingService(fp, clock), () -> new Principal("operator", "operator", "unit-1", false, true));
                    OfferNextInPort.OfferNextOutput out = offerNext.execute(new OfferNextInPort.OfferNextCommand("slot-1", EXPIRES_AT));
                    successCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        // All should succeed and return same offer (no duplicates)
        assertEquals(10, successCount.get());
        assertEquals(1, fp.fakeOffers().findBySlot("slot-1").stream().filter(SlotOffer::isPending).count());
    }

    @Test
    void metricsAfterFullFlow() {
        FakePersistence fp = new FakePersistence();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        CreateSlotInPort createSlot = new CreateSlotUseCase(clock, fp.fakeSlots(), () -> new Principal("operator", "operator", "unit-1", false, true));
        DeclareInterestInPort declareInterest = new DeclareInterestUseCase(clock, fp.fakeInterests(), () -> new Principal("patient-1", "actor-1", "unit-1", true, false));
        OfferNextInPort offerNext = new OfferNextUseCase(matchingService(fp, clock), () -> new Principal("operator", "operator", "unit-1", false, true));
        AcceptOfferInPort acceptOffer = new AcceptOfferUseCase(matchingService(fp, clock), () -> new Principal("patient-1", "actor-1", "unit-1", true, false));
        QueryMetricsInPort queryMetrics = new QueryMetricsUseCase(fp.metricsGateway(), () -> new Principal("operator", "operator", "unit-1", false, true));

        createSlot.execute(new CreateSlotInPort.CreateSlotCommand("slot-1", unit, service, windows));
        declareInterest.execute(new DeclareInterestInPort.DeclareInterestCommand("interest-1", unit, service, windows));
        OfferNextInPort.OfferNextOutput offerOut = offerNext.execute(new OfferNextInPort.OfferNextCommand("slot-1", EXPIRES_AT));
        acceptOffer.execute(new AcceptOfferInPort.AcceptOfferCommand(offerOut.offerId()));

        QueryMetricsInPort.QueryMetricsOutput metricsOut = queryMetrics.execute(new QueryMetricsInPort.QueryMetricsCommand(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z")));

        assertEquals(1, metricsOut.liberatedSlotsCount());
        assertEquals(1, metricsOut.recoveredSlotsCount());
        assertEquals(1.0, metricsOut.rate());
    }

    @Test
    void eventsAndNotificationsPublished() {
        FakePersistence fp = new FakePersistence();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        CreateSlotInPort createSlot = new CreateSlotUseCase(clock, fp.fakeSlots(), () -> new Principal("operator", "operator", "unit-1", false, true));
        DeclareInterestInPort declareInterest = new DeclareInterestUseCase(clock, fp.fakeInterests(), () -> new Principal("patient-1", "actor-1", "unit-1", true, false));
        OfferNextInPort offerNext = new OfferNextUseCase(matchingService(fp, clock), () -> new Principal("operator", "operator", "unit-1", false, true));
        AcceptOfferInPort acceptOffer = new AcceptOfferUseCase(matchingService(fp, clock), () -> new Principal("patient-1", "actor-1", "unit-1", true, false));

        createSlot.execute(new CreateSlotInPort.CreateSlotCommand("slot-1", unit, service, windows));
        declareInterest.execute(new DeclareInterestInPort.DeclareInterestCommand("interest-1", unit, service, windows));
        OfferNextInPort.OfferNextOutput offerOut = offerNext.execute(new OfferNextInPort.OfferNextCommand("slot-1", EXPIRES_AT));
        acceptOffer.execute(new AcceptOfferInPort.AcceptOfferCommand(offerOut.offerId()));

        assertEquals(2, fp.fakeEvents().count());
        assertEquals(List.of("OFFER_CREATED", "OFFER_ACCEPTED"),
                fp.fakeEvents().all().stream().map(FakeEventPublisher.PublishedEvent::eventType).toList());
        assertEquals(2, fp.fakeNotifications().count());
        assertEquals(List.of(offerOut.offerId() + ":OFFER_CREATED", offerOut.offerId() + ":OFFER_ACCEPTED"),
                fp.fakeNotifications().all().stream()
                        .map(FakeNotificationSender.SentNotification::notificationId)
                        .toList());
    }

    private com.fiap.vagacerta.application.service.MatchingService matchingService(FakePersistence fp, Clock clock) {
        return new com.fiap.vagacerta.application.service.MatchingService(
                clock,
                fp.slotGateway(),
                fp.interestGateway(),
                fp.offerGateway(),
                fp.atomicOperation(),
                fp.eventPublisher(),
                fp.notificationSender());
    }
}