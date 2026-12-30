package com.fiap.vagacerta.domain.offer;

import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import com.fiap.vagacerta.domain.shared.test.TestClock;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotOfferDomainTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    private static TestClock clockAt(Instant instant) {
        return TestClock.at(instant);
    }

    private static LiberatedSlot createSlot() {
        Unit unit = new Unit("U001", "Unidade Teste");
        Service service = new Service("S001", "Serviço Teste");
        Window window = new Window(Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T12:00:00Z"));
        return LiberatedSlot.create("slot-1", unit, service, java.util.Collections.singletonList(window), clockAt(NOW));
    }

    @Test
    void createOfferWithNullIdThrows() {
        assertThrows(NullPointerException.class, () -> SlotOffer.create(null, createSlot(), NOW.plusSeconds(3600), clockAt(NOW)));
    }

    @Test
    void createOfferWithNullSlotThrows() {
        assertThrows(NullPointerException.class, () -> SlotOffer.create("offer-1", null, NOW.plusSeconds(3600), clockAt(NOW)));
    }

    @Test
    void createOfferWithNullExpiresAtThrows() {
        assertThrows(NullPointerException.class, () -> SlotOffer.create("offer-1", createSlot(), null, clockAt(NOW)));
    }

    @Test
    void createOfferWithExpiredExpiresAtThrows() {
        Instant expired = NOW.minusSeconds(3600);
        assertThrows(IllegalArgumentException.class, () -> SlotOffer.create("offer-1", createSlot(), expired, clockAt(NOW)));
    }

    @Test
    void createOfferWithEqualsExpiresAtThrows() {
        Instant equal = NOW;
        assertThrows(IllegalArgumentException.class, () -> SlotOffer.create("offer-1", createSlot(), equal, clockAt(NOW)));
    }

    @Test
    void createOfferIsPending() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", "interest-1", createSlot(), expiresAt, clockAt(NOW));
        assertTrue(offer.isPending());
        assertEquals("interest-1", offer.interestId());
        assertEquals(OfferState.PENDING, offer.state());
    }

    @Test
    void createOfferForRecoveredSlotThrows() {
        LiberatedSlot slot = createSlot();
        slot.offer(clockAt(NOW));
        slot.recover(clockAt(NOW));
        assertThrows(IllegalStateException.class, () -> SlotOffer.create("offer-1", slot, NOW.plusSeconds(3600), clockAt(NOW)));
    }

    @Test
    void acceptMovesToAccepted() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.accept(clockAt(NOW));
        assertTrue(offer.isAccepted());
        assertEquals(OfferState.ACCEPTED, offer.state());
    }

    @Test
    void acceptAfterExpiryThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        Clock expiredClock = clockAt(expiresAt.plusSeconds(1));
        assertThrows(IllegalStateException.class, () -> offer.accept(expiredClock));
    }

    @Test
    void acceptAtExpiryThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        Clock equalClock = clockAt(expiresAt);
        assertThrows(IllegalStateException.class, () -> offer.accept(equalClock));
    }

    @Test
    void acceptTwiceThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.accept(clockAt(NOW));
        assertThrows(IllegalStateException.class, () -> offer.accept(clockAt(NOW)));
    }

    @Test
    void declineMovesToDeclined() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.decline(clockAt(NOW));
        assertTrue(offer.isDeclined());
        assertEquals(OfferState.DECLINED, offer.state());
    }

    @Test
    void declineTwiceThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.decline(clockAt(NOW));
        assertThrows(IllegalStateException.class, () -> offer.decline(clockAt(NOW)));
    }

    @Test
    void acceptOnDeclinedThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.decline(clockAt(NOW));
        assertThrows(IllegalStateException.class, () -> offer.accept(clockAt(NOW)));
    }

    @Test
    void expireBeforeExpiryThrowsAndRemainsPending() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        assertThrows(IllegalArgumentException.class, () -> offer.expire(clockAt(NOW.plusSeconds(3599))));
        assertTrue(offer.isPending());
    }

    @Test
    void expireAtExpirySetsExpired() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.expire(clockAt(expiresAt));
        assertTrue(offer.isExpired());
        assertEquals(OfferState.EXPIRED, offer.state());
    }

    @Test
    void expireAfterExpirySetsExpired() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.expire(clockAt(expiresAt.plusSeconds(1)));
        assertTrue(offer.isExpired());
        assertEquals(OfferState.EXPIRED, offer.state());
    }

    @Test
    void expireOnAcceptedOrDeclinedOfferThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer accepted = SlotOffer.create("accepted", createSlot(), expiresAt, clockAt(NOW));
        accepted.accept(clockAt(NOW));
        assertThrows(IllegalStateException.class, () -> accepted.expire(clockAt(expiresAt)));

        SlotOffer declined = SlotOffer.create("declined", createSlot(), expiresAt, clockAt(NOW));
        declined.decline(clockAt(NOW));
        assertThrows(IllegalStateException.class, () -> declined.expire(clockAt(expiresAt)));
    }

    @Test
    void expireTwiceThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.expire(clockAt(expiresAt));
        assertThrows(IllegalStateException.class, () -> offer.expire(clockAt(expiresAt)));
    }

    @Test
    void rejectExpiredBeforeExpiryThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        Clock beforeExpiry = clockAt(NOW.plusSeconds(60));
        assertThrows(IllegalArgumentException.class, () -> offer.rejectExpired(beforeExpiry));
    }

    @Test
    void rejectExpiredAtExpirySetsExpired() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        Clock equalClock = clockAt(expiresAt);
        offer.rejectExpired(equalClock);
        assertTrue(offer.isExpired());
        assertEquals(OfferState.EXPIRED, offer.state());
    }

    @Test
    void rejectExpiredAfterExpirySetsExpired() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        Clock afterExpiry = clockAt(expiresAt.plusSeconds(10));
        offer.rejectExpired(afterExpiry);
        assertTrue(offer.isExpired());
        assertEquals(OfferState.EXPIRED, offer.state());
    }

    @Test
    void rejectExpiredOnTerminalStateThrows() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        offer.decline(clockAt(NOW));
        assertThrows(IllegalStateException.class, () -> offer.rejectExpired(clockAt(expiresAt.plusSeconds(10))));
    }

    @Test
    void isStillValidAtBoundary() {
        Instant expiresAt = NOW.plusSeconds(3600);
        SlotOffer offer = SlotOffer.create("offer-1", createSlot(), expiresAt, clockAt(NOW));
        assertTrue(offer.isStillValidAt(NOW.plusSeconds(3599)));
        assertFalse(offer.isStillValidAt(expiresAt));
        assertFalse(offer.isStillValidAt(NOW.plusSeconds(3601)));
    }
}
