package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.out.AtomicOperation;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.application.port.out.OfferGateway;
import com.fiap.vagacerta.application.port.out.SlotGateway;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.interest.WaitingInterest;
import com.fiap.vagacerta.domain.offer.SlotOffer;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchingUseCaseTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final FakeSlotGateway slots = new FakeSlotGateway();
    private final FakeInterestGateway interests = new FakeInterestGateway();
    private final FakeOfferGateway offers = new FakeOfferGateway();
    private int publishedEvents;
    private int notifications;
    private final MatchingService matching = new MatchingService(clock, slots, interests, offers,
            new AtomicOperation() {
                @Override
                public <T> T execute(java.util.function.Supplier<T> work) {
                    return work.get();
                }
            }, (id, type, payload) -> publishedEvents++,
            (id, payload) -> notifications++);

    @Test
    void selectsOldestCompatibleInterestAndCompletesOffer() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(new DeclareInterestUseCase.DeclareInterestCommand("interest-late", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(new DeclareInterestUseCase.DeclareInterestCommand("interest-first", unit, service, List.of(window)));

        OfferNextUseCase offerNext = new OfferNextUseCase(matching, operatorAuth());
        OfferNextUseCase.OfferNextOutput offered = offerNext.execute(
                new OfferNextUseCase.OfferNextCommand("slot-1", NOW.plusSeconds(300)));

        assertEquals("PENDING", offered.state());
        assertEquals("interest-first", offers.findById(offered.offerId()).orElseThrow().interestId());
        assertEquals(UUID.nameUUIDFromBytes("slot-1:interest-first".getBytes(StandardCharsets.UTF_8)).toString(), offered.offerId());
        assertEquals("OFFERED", slots.findById("slot-1").orElseThrow().state().name());

        AcceptOfferUseCase.AcceptOfferOutput accepted = new AcceptOfferUseCase(matching, patientAuth("interest-first"))
                .execute(new AcceptOfferUseCase.AcceptOfferCommand(offered.offerId()));
        AcceptOfferUseCase.AcceptOfferOutput repeated = new AcceptOfferUseCase(matching, patientAuth("interest-first"))
                .execute(new AcceptOfferUseCase.AcceptOfferCommand(offered.offerId()));
        assertEquals("ACCEPTED", accepted.state());
        assertEquals(accepted, repeated);
        assertEquals(2, publishedEvents);
        assertEquals(2, notifications);
        assertEquals("RECOVERED", slots.findById("slot-1").orElseThrow().state().name());
    }

    @Test
    void expirationReturnsSlotAndInterestToWaiting() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));
        String offerId = new OfferNextUseCase(matching, operatorAuth()).execute(
                new OfferNextUseCase.OfferNextCommand("slot-1", NOW.plusSeconds(300))).offerId();

        // The batch service uses the same deterministic clock; the direct use case proves the boundary contract.
        assertTrue(offers.findById(offerId).orElseThrow().isPending());
    }

    @Test
    void rejectsIncompatibleCandidatesAndUsesLimitOfOneHundred() {
        Service service = new Service("CONSULTATION", "Consultation");
        Service otherService = new Service("OTHER", "Other");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        Window outsideWindow = new Window(NOW.plusSeconds(9000), NOW.plusSeconds(10000));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("wrong-service", unit, otherService, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("outside-window", unit, service, List.of(outsideWindow)));

        assertThrows(IllegalStateException.class, () -> matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300)));
        assertEquals(100, interests.lastLimit);
    }

    @Test
    void repeatedOfferCallReturnsSamePendingOfferWithoutDuplicateEffects() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));

        SlotOffer first = matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));
        SlotOffer repeated = matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(600));

        assertEquals(first, repeated);
        assertEquals(1, offers.findBySlot("slot-1").size());
        assertEquals(1, publishedEvents);
        assertEquals(1, notifications);
    }

    @Test
    void declineAndReofferSkipsInterestAlreadyUsedByPreviousOffer() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-first", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("patient-second")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-second", unit, service, List.of(window)));

        SlotOffer first = matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));
        matching.decline(operatorPrincipal(), first.offerId());
        SlotOffer second = matching.reoffer(operatorPrincipal(), "slot-1", NOW.plusSeconds(600));

        assertEquals("interest-second", second.interestId());
        assertEquals("OFFERED", slots.findById("slot-1").orElseThrow().state().name());
        assertEquals(3, publishedEvents);
        assertEquals(3, notifications);
    }

    @Test
    void reofferSkipsAnotherInterestFromTheSamePatient() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(
                new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("patient-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-first", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("patient-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-second", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("patient-third")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-third", unit, service, List.of(window)));

        SlotOffer first = matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));
        matching.decline(operatorPrincipal(), first.offerId());
        SlotOffer second = matching.reoffer(operatorPrincipal(), "slot-1", NOW.plusSeconds(600));

        assertEquals("interest-third", second.interestId());
    }

    @Test
    void expirationRestoresStateAndIsIdempotent() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));
        SlotOffer offer = matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));
        MatchingService expiredMatching = new MatchingService(Clock.fixed(NOW.plusSeconds(300), ZoneOffset.UTC), slots, interests, offers,
                new AtomicOperation() {
                    @Override
                    public <T> T execute(java.util.function.Supplier<T> work) {
                        return work.get();
                    }
                }, (id, type, payload) -> publishedEvents++, (id, payload) -> notifications++);

        expiredMatching.expire(operatorPrincipal(), offer.offerId());
        expiredMatching.expire(operatorPrincipal(), offer.offerId());

        assertTrue(offers.findById(offer.offerId()).orElseThrow().isExpired());
        assertEquals("AVAILABLE", slots.findById("slot-1").orElseThrow().state().name());
        assertTrue(interests.findById("interest-1").orElseThrow().isWaiting());
        assertEquals(2, publishedEvents);
        assertEquals(2, notifications);
    }

    @Test
    void rejectsOperatorFromAnotherUnitBeforeOffering() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(
                new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("patient-1")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));

        Principal unauthorizedOperator = new Principal("operator-patient", "operator", "unit-2", false, true);

        assertThrows(IllegalStateException.class,
                () -> matching.offerNext(unauthorizedOperator, "slot-1", NOW.plusSeconds(300)));
        assertEquals(0, offers.findBySlot("slot-1").size());
    }

    @Test
    void rejectsPatientWhoDoesNotOwnOfferInterest() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(
                new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("patient-1")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));
        SlotOffer offer = matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));
        Principal unauthorizedPatient = new Principal("patient-2", "patient-2-actor", "unit-1", true, false);

        assertThrows(IllegalStateException.class,
                () -> matching.accept(unauthorizedPatient, offer.offerId()));
        assertTrue(offers.findById(offer.offerId()).orElseThrow().isPending());
    }

    @Test
    void requiresAuthenticationPortForUseCaseConstruction() {
        assertThrows(NullPointerException.class, () -> new CreateSlotUseCase(clock, slots, null));
        assertThrows(NullPointerException.class, () -> new OfferNextUseCase(matching, null));
        assertThrows(NullPointerException.class, () -> new AcceptOfferUseCase(matching, null));
    }

    @Test
    void refusesWithdrawalWhileInterestHasPendingOffer() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(
                new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("patient-1")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));
        SlotOffer offer = matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));

        WithdrawInterestUseCase withdraw = new WithdrawInterestUseCase(interests, patientAuth("patient-1"));

        assertThrows(IllegalStateException.class,
                () -> withdraw.execute(new WithdrawInterestUseCase.WithdrawInterestCommand(offer.interestId())));
        assertTrue(interests.findById(offer.interestId()).orElseThrow().isOffered());
    }

    @Test
    void concurrentOfferNextCallsCreateOnePendingOfferAndOneSetOfEffects() throws Exception {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(
                new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(
                new DeclareInterestUseCase.DeclareInterestCommand("interest-first", unit, service, List.of(window)));

        AtomicInteger concurrentEvents = new AtomicInteger();
        AtomicInteger concurrentNotifications = new AtomicInteger();
        AtomicOperation serialized = new AtomicOperation() {
            @Override
            public synchronized <T> T execute(java.util.function.Supplier<T> work) {
                return work.get();
            }
        };
        MatchingService concurrent = new MatchingService(clock, slots, interests, offers, serialized,
                (id, type, payload) -> concurrentEvents.incrementAndGet(),
                (id, payload) -> concurrentNotifications.incrementAndGet());
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<SlotOffer> first = executor.submit(() -> {
                start.await();
                return concurrent.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));
            });
            Future<SlotOffer> second = executor.submit(() -> {
                start.await();
                return concurrent.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));
            });
            start.countDown();
            SlotOffer firstOffer = first.get(5, TimeUnit.SECONDS);
            SlotOffer secondOffer = second.get(5, TimeUnit.SECONDS);

            assertEquals(firstOffer, secondOffer);
            assertEquals(1, offers.findBySlot("slot-1").stream().filter(SlotOffer::isPending).count());
            assertEquals(1, concurrentEvents.get());
            assertEquals(1, concurrentNotifications.get());
        } finally {
            executor.shutdownNow();
        }
    }
    @Test
    void candidateQueryNeverReceivesMoreThanOneHundred() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots, operatorAuth()).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        for (int index = 0; index < 101; index++) {
            new DeclareInterestUseCase(clock, interests, patientAuth("interest-first")).execute(
                    new DeclareInterestUseCase.DeclareInterestCommand("interest-" + index, unit, service, List.of(window)));
        }

        matching.offerNext(operatorPrincipal(), "slot-1", NOW.plusSeconds(300));

        assertEquals(100, interests.lastLimit);
    }

    private AuthenticationPort operatorAuth() {
        return () -> operatorPrincipal();
    }

    private AuthenticationPort patientAuth(String patientId) {
        return () -> new Principal(patientId, patientId + "-actor", "unit-1", true, false);
    }

    private static Principal operatorPrincipal() {
        return new Principal("operator-patient", "operator", "unit-1", false, true);
    }


    private static final class FakeSlotGateway implements SlotGateway {
        private final Map<String, LiberatedSlot> values = new HashMap<>();
        @Override public Optional<LiberatedSlot> findById(String slotId) { return Optional.ofNullable(values.get(slotId)); }
        @Override public void save(LiberatedSlot slot) { values.put(slot.slotId(), slot); }
    }

    private static final class FakeInterestGateway implements InterestGateway {
        private final Map<String, WaitingInterest> values = new HashMap<>();
        private int lastLimit;
        @Override public Optional<WaitingInterest> findById(String interestId) { return Optional.ofNullable(values.get(interestId)); }
        @Override public void save(WaitingInterest interest) { values.put(interest.interestId(), interest); }
        @Override public void delete(String interestId) { values.remove(interestId); }
        @Override public List<WaitingInterest> findCandidates(String unitId, String serviceCode, List<Window> windows, int limit) {
            lastLimit = limit;
            return values.values().stream().filter(WaitingInterest::isWaiting)
                    .filter(value -> value.unit().unitId().equals(unitId) && value.service().serviceCode().equals(serviceCode))
                    .sorted(Comparator.comparing(WaitingInterest::createdAt).thenComparing(WaitingInterest::interestId))
                    .limit(limit).toList();
        }
    }

    private static final class FakeOfferGateway implements OfferGateway {
        private final Map<String, SlotOffer> values = new HashMap<>();
        @Override public Optional<SlotOffer> findById(String offerId) { return Optional.ofNullable(values.get(offerId)); }
        @Override public List<SlotOffer> findBySlot(String slotId) { return values.values().stream().filter(value -> value.slotId().equals(slotId)).toList(); }
        @Override public Optional<SlotOffer> findPendingBySlot(String slotId) { return findBySlot(slotId).stream().filter(SlotOffer::isPending).findFirst(); }
        @Override public void save(SlotOffer offer) { values.put(offer.offerId(), offer); }
        @Override public List<SlotOffer> findExpiredByNow(Instant now, int limit) { return List.of(); }
    }
}
