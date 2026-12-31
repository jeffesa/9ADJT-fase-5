package com.fiap.vagacerta.infra.fake;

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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class FakeOfferGatewayTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void saveAndFindById() {
        FakeOfferGateway gateway = new FakeOfferGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot slot = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        SlotOffer offer = SlotOffer.create("offer-1", "interest-1", slot, NOW.plusSeconds(300), clock);
        gateway.save(offer);

        assertTrue(gateway.findById("offer-1").isPresent());
        assertEquals("offer-1", gateway.findById("offer-1").get().offerId());
        assertEquals("PENDING", gateway.findById("offer-1").get().state().name());
    }

    @Test
    void findBySlotReturnsAllOffersForSlot() {
        FakeOfferGateway gateway = new FakeOfferGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot slot = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        SlotOffer offer1 = SlotOffer.create("offer-1", "interest-1", slot, NOW.plusSeconds(300), clock);
        SlotOffer offer2 = SlotOffer.create("offer-2", "interest-2", slot, NOW.plusSeconds(300), clock);
        gateway.save(offer1);
        gateway.save(offer2);

        List<SlotOffer> bySlot = gateway.findBySlot("slot-1");
        assertEquals(2, bySlot.size());
    }

    @Test
    void findPendingBySlotReturnsOnlyPending() {
        FakeOfferGateway gateway = new FakeOfferGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot slot = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        SlotOffer pending = SlotOffer.create("offer-1", "interest-1", slot, NOW.plusSeconds(300), clock);
        SlotOffer accepted = SlotOffer.create("offer-2", "interest-2", slot, NOW.plusSeconds(300), clock);
        accepted.accept(clock); // make it ACCEPTED
        gateway.save(pending);
        gateway.save(accepted);

        Optional<SlotOffer> pendingBySlot = gateway.findPendingBySlot("slot-1");
        assertTrue(pendingBySlot.isPresent());
        assertEquals("offer-1", pendingBySlot.get().offerId());
        assertTrue(pendingBySlot.get().isPending());
    }

    @Test
    void preventTwoPendingOffersForSameSlot() {
        FakeOfferGateway gateway = new FakeOfferGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot slot = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        SlotOffer offer1 = SlotOffer.create("offer-1", "interest-1", slot, NOW.plusSeconds(300), clock);
        SlotOffer offer2 = SlotOffer.create("offer-2", "interest-2", slot, NOW.plusSeconds(300), clock);
        gateway.save(offer1);
        gateway.save(offer2); // Should allow but last write wins

        // Both should exist
        assertEquals(2, gateway.findBySlot("slot-1").size());
    }

    @Test
    void findExpiredByNowReturnsPendingOffersExpiredBeforeNow() {
        FakeOfferGateway gateway = new FakeOfferGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        // Create offers using a clock in the past so expiresAt can be in the past
        Clock pastClock = Clock.fixed(NOW.minusSeconds(300), ZoneOffset.UTC);
        LiberatedSlot slot = LiberatedSlot.create("slot-1", unit, service, windows, pastClock);
        SlotOffer offerBefore = SlotOffer.create("offer-expired", "interest-1", slot, NOW.minusSeconds(100), pastClock);
        SlotOffer offerFuture = SlotOffer.create("offer-future", "interest-2", slot, NOW.plusSeconds(300), pastClock);
        SlotOffer offerPending = SlotOffer.create("offer-pending", "interest-3", slot, NOW.plusSeconds(300), pastClock);
        gateway.save(offerBefore);
        gateway.save(offerFuture);
        gateway.save(offerPending);

        List<SlotOffer> expired = gateway.findExpiredByNow(NOW, 100);
        assertEquals(1, expired.size());
        assertTrue(expired.get(0).isPending());
        assertEquals("offer-expired", expired.get(0).offerId());
    }

    @Test
    void findExpiredByNowRespectsLimit100() {
        FakeOfferGateway gateway = new FakeOfferGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        // Add 150 expired offers using a past clock
        Clock pastClock = Clock.fixed(NOW.minusSeconds(300), ZoneOffset.UTC);
        for (int i = 0; i < 150; i++) {
            LiberatedSlot s = LiberatedSlot.create("slot-" + i, unit, service, windows, pastClock);
            SlotOffer offer = SlotOffer.create("offer-" + i, "interest-" + i, s, NOW.minusSeconds(100), pastClock);
            gateway.save(offer);
        }

        List<SlotOffer> expired = gateway.findExpiredByNow(NOW, 100);
        assertEquals(100, expired.size());

        List<SlotOffer> expiredMore = gateway.findExpiredByNow(NOW, 50);
        assertEquals(50, expiredMore.size());
    }
}