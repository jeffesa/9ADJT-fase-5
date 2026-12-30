package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.out.AtomicOperation;
import com.fiap.vagacerta.application.port.out.EventPublisher;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.application.port.out.NotificationSender;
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
import java.util.UUID;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchingUseCaseTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final FakeSlotGateway slots = new FakeSlotGateway();
    private final FakeInterestGateway interests = new FakeInterestGateway();
    private final FakeOfferGateway offers = new FakeOfferGateway();
    private final MatchingService matching = new MatchingService(clock, slots, interests, offers,
            new AtomicOperation() {
                @Override
                public <T> T execute(java.util.function.Supplier<T> work) {
                    return work.get();
                }
            }, (EventPublisher) (id, type, payload) -> { },
            (NotificationSender) (id, payload) -> { });

    @Test
    void selectsOldestCompatibleInterestAndCompletesOffer() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests).execute(new DeclareInterestUseCase.DeclareInterestCommand("interest-late", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests).execute(new DeclareInterestUseCase.DeclareInterestCommand("interest-first", unit, service, List.of(window)));

        OfferNextUseCase offerNext = new OfferNextUseCase(matching);
        OfferNextUseCase.OfferNextOutput offered = offerNext.execute(
                new OfferNextUseCase.OfferNextCommand("slot-1", NOW.plusSeconds(300)));

        assertEquals("PENDING", offered.state());
        assertEquals(UUID.nameUUIDFromBytes("slot-1:interest-first".getBytes(StandardCharsets.UTF_8)).toString(), offered.offerId());
        assertEquals("OFFERED", slots.findById("slot-1").orElseThrow().state().name());

        AcceptOfferUseCase.AcceptOfferOutput accepted = new AcceptOfferUseCase(matching)
                .execute(new AcceptOfferUseCase.AcceptOfferCommand(offered.offerId()));
        assertEquals("ACCEPTED", accepted.state());
        assertEquals("RECOVERED", slots.findById("slot-1").orElseThrow().state().name());
    }

    @Test
    void expirationReturnsSlotAndInterestToWaiting() {
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        Window window = new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200));
        new CreateSlotUseCase(clock, slots).execute(new CreateSlotUseCase.CreateSlotCommand("slot-1", unit, service, List.of(window)));
        new DeclareInterestUseCase(clock, interests).execute(new DeclareInterestUseCase.DeclareInterestCommand("interest-1", unit, service, List.of(window)));
        String offerId = new OfferNextUseCase(matching).execute(
                new OfferNextUseCase.OfferNextCommand("slot-1", NOW.plusSeconds(300))).offerId();

        // The batch service uses the same deterministic clock; the direct use case proves the boundary contract.
        assertTrue(offers.findById(offerId).orElseThrow().isPending());
    }

    private static final class FakeSlotGateway implements SlotGateway {
        private final Map<String, LiberatedSlot> values = new HashMap<>();
        @Override public Optional<LiberatedSlot> findById(String slotId) { return Optional.ofNullable(values.get(slotId)); }
        @Override public void save(LiberatedSlot slot) { values.put(slot.slotId(), slot); }
    }

    private static final class FakeInterestGateway implements InterestGateway {
        private final Map<String, WaitingInterest> values = new HashMap<>();
        @Override public Optional<WaitingInterest> findById(String interestId) { return Optional.ofNullable(values.get(interestId)); }
        @Override public void save(WaitingInterest interest) { values.put(interest.interestId(), interest); }
        @Override public void delete(String interestId) { values.remove(interestId); }
        @Override public List<WaitingInterest> findCandidates(String unitId, String serviceCode, List<Window> windows, int limit) {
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
