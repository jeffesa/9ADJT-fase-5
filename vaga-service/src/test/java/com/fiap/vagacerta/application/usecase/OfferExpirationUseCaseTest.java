package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.out.AtomicOperation;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.application.port.out.OfferGateway;
import com.fiap.vagacerta.application.port.out.SlotGateway;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.application.service.OfferExpirationService;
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
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfferExpirationUseCaseTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant EXPIRES_AT = NOW.plusSeconds(300);

    @Test
    void expiresOfferAtBoundaryAndReoffersNextInterest() {
        TestContext context = new TestContext();
        context.createSlotAndInterests();
        SlotOffer original = context.initialMatching.offerNext(context.operatorPrincipal(), "slot-1", EXPIRES_AT);
        OfferExpirationService expiration = context.expirationService();

        ExpireOffersBatchUseCase batchUseCase = new ExpireOffersBatchUseCase(expiration);
        assertEquals(1, batchUseCase.execute(new ExpireOffersBatchUseCase.ExpireOffersBatchCommand(1)).processed());

        assertTrue(context.offers.findById(original.offerId()).orElseThrow().isExpired());
        SlotOffer replacement = context.offers.findPendingBySlot("slot-1").orElseThrow();
        assertEquals("interest-2", replacement.interestId());
        assertEquals(EXPIRES_AT.plusSeconds(300), replacement.expiresAt());
        assertEquals("OFFERED", context.slots.findById("slot-1").orElseThrow().state().name());
    }

    @Test
    void expirationProcessesOnlyOneOfTwoExpiredOffersWhenLimitIsOne() {
        TestContext context = new TestContext();
        context.createSlotAndInterests();
        context.createSecondSlotAndInterest();
        SlotOffer first = context.initialMatching.offerNext(context.operatorPrincipal(), "slot-1", EXPIRES_AT);
        SlotOffer second = context.initialMatching.offerNext(context.operatorPrincipal(), "slot-2", EXPIRES_AT);

        assertEquals(1, context.expirationService().expirePendingOffers(1));

        assertEquals(1, List.of(first, second).stream().filter(offer -> offer.isExpired()).count());
        assertEquals(1, List.of(first, second).stream().filter(offer -> offer.isPending()).count());
        assertEquals(1, context.offers.lastLimit);
    }
    @Test
    void repeatedExecutionIsIdempotentAndRespectsBatchLimit() {
        TestContext context = new TestContext();
        context.createSlotAndInterests();
        SlotOffer original = context.initialMatching.offerNext(context.operatorPrincipal(), "slot-1", EXPIRES_AT);
        OfferExpirationService expiration = context.expirationService();

        assertEquals(1, expiration.expirePendingOffers(1));
        int effectsAfterFirstRun = context.publishedEvents.get();
        assertEquals(0, expiration.expirePendingOffers(1));

        assertEquals(effectsAfterFirstRun, context.publishedEvents.get());
        assertTrue(context.offers.findById(original.offerId()).orElseThrow().isExpired());
        assertEquals(2, context.offers.findBySlot("slot-1").size());
        assertEquals(1, context.offers.lastLimit);
        assertEquals(EXPIRES_AT, context.offers.lastNow);
    }

    @Test
    void rejectsNonPositiveLimit() {
        TestContext context = new TestContext();

        assertThrows(IllegalArgumentException.class, () -> context.expirationService().expirePendingOffers(0));
    }

    private static final class TestContext {
        private final Clock initialClock = Clock.fixed(NOW, ZoneOffset.UTC);
        private final Clock expirationClock = Clock.fixed(EXPIRES_AT, ZoneOffset.UTC);
        private final FakeSlotGateway slots = new FakeSlotGateway();
        private final FakeInterestGateway interests = new FakeInterestGateway();
        private final FakeOfferGateway offers = new FakeOfferGateway();
        private final AtomicInteger publishedEvents = new AtomicInteger();
        private final MatchingService initialMatching = matchingService(initialClock);

        private void createSlotAndInterests() {
            Service service = new Service("CONSULTATION", "Consultation");
            Unit unit = new Unit("unit-1", "Unit 1");
            Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
            new CreateSlotUseCase(initialClock, slots, operatorAuth()).execute(
                    new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
            new DeclareInterestUseCase(initialClock, interests, patientAuth("patient-1")).execute(
                    new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));
            new DeclareInterestUseCase(initialClock, interests, patientAuth("patient-2")).execute(
                    new DeclareInterestUseCase.DeclareInterestCommand("interest-2", unit, service, List.of(window)));
        }

        private void createSecondSlotAndInterest() {
            Service service = new Service("CONSULTATION", "Consultation");
            Unit unit = new Unit("unit-1", "Unit 1");
            Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
            new CreateSlotUseCase(initialClock, slots, operatorAuth()).execute(
                    new CreateSlotUseCase.CreateSlotCommand("slot-2", unit, service, List.of(window)));
            new DeclareInterestUseCase(initialClock, interests, patientAuth("patient-3")).execute(
                    new DeclareInterestUseCase.DeclareInterestCommand("interest-3", unit, service, List.of(window)));
        }
        private OfferExpirationService expirationService() {
            return new OfferExpirationService(expirationClock, offers, matchingService(expirationClock));
        }


        private AuthenticationPort operatorAuth() {
            return () -> operatorPrincipal();
        }

        private AuthenticationPort patientAuth(String patientId) {
            return () -> new Principal(patientId, patientId + "-actor", "unit-1", true, false);
        }

        private Principal operatorPrincipal() {
            return new Principal("operator-patient", "operator", "unit-1", false, true);
        }
        private MatchingService matchingService(Clock clock) {
            return new MatchingService(clock, slots, interests, offers,
                    new AtomicOperation() {
                        @Override
                        public <T> T execute(java.util.function.Supplier<T> work) {
                            return work.get();
                        }
                    }, (id, type, payload) -> publishedEvents.incrementAndGet(),
                    (id, payload) -> { });
        }
    }

    private static final class FakeSlotGateway implements SlotGateway {
        private final Map<String, LiberatedSlot> values = new HashMap<>();

        @Override
        public Optional<LiberatedSlot> findById(String slotId) {
            return Optional.ofNullable(values.get(slotId));
        }

        @Override
        public void save(LiberatedSlot slot) {
            values.put(slot.slotId(), slot);
        }
    }

    private static final class FakeInterestGateway implements InterestGateway {
        private final Map<String, WaitingInterest> values = new HashMap<>();

        @Override
        public Optional<WaitingInterest> findById(String interestId) {
            return Optional.ofNullable(values.get(interestId));
        }

        @Override
        public void save(WaitingInterest interest) {
            values.put(interest.interestId(), interest);
        }

        @Override
        public void delete(String interestId) {
            values.remove(interestId);
        }

        @Override
        public List<WaitingInterest> findCandidates(String unitId, String serviceCode, List<Window> windows, int limit) {
            return values.values().stream()
                    .filter(WaitingInterest::isWaiting)
                    .filter(value -> value.unit().unitId().equals(unitId))
                    .filter(value -> value.service().serviceCode().equals(serviceCode))
                    .sorted(Comparator.comparing(WaitingInterest::enteredAt)
                            .thenComparing(WaitingInterest::interestId))
                    .limit(limit)
                    .toList();
        }
    }

    private static final class FakeOfferGateway implements OfferGateway {
        private final Map<String, SlotOffer> values = new HashMap<>();
        private Instant lastNow;
        private int lastLimit;

        @Override
        public Optional<SlotOffer> findById(String offerId) {
            return Optional.ofNullable(values.get(offerId));
        }

        @Override
        public List<SlotOffer> findBySlot(String slotId) {
            return values.values().stream().filter(value -> value.slotId().equals(slotId)).toList();
        }

        @Override
        public Optional<SlotOffer> findPendingBySlot(String slotId) {
            return findBySlot(slotId).stream().filter(SlotOffer::isPending).findFirst();
        }

        @Override
        public void save(SlotOffer offer) {
            values.put(offer.offerId(), offer);
        }

        @Override
        public List<SlotOffer> findExpiredByNow(Instant now, int limit) {
            lastNow = now;
            lastLimit = limit;
            return values.values().stream()
                    .filter(SlotOffer::isPending)
                    .filter(value -> !value.expiresAt().isAfter(now))
                    .limit(limit)
                    .toList();
        }
    }
}
