package com.fiap.vagacerta.domain.offer;

import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public final class SlotOffer {

    private final String offerId;
    private final String slotId;
    private final String interestId;
    private final LiberatedSlot slot;
    private final Instant expiresAt;
    private OfferState state;

    private SlotOffer(String offerId, String slotId, String interestId, LiberatedSlot slot, Instant expiresAt, OfferState state) {
        this.offerId = Objects.requireNonNull(offerId, "offerId cannot be null");
        this.slotId = Objects.requireNonNull(slotId, "slotId cannot be null");
        this.interestId = Objects.requireNonNull(interestId, "interestId cannot be null");
        this.slot = Objects.requireNonNull(slot, "slot cannot be null");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt cannot be null");
        this.state = Objects.requireNonNull(state, "state cannot be null");
    }

    public static SlotOffer create(String offerId, String interestId, LiberatedSlot slot, Instant expiresAt, Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        Instant validNow = clock.instant();
        if (!validNow.isBefore(expiresAt)) {
            throw new IllegalArgumentException("expiresAt must be after now: expiresAt=" + expiresAt + ", now=" + validNow);
        }
        if (slot.isRecovered()) {
            throw new IllegalStateException("Cannot create offer for recovered slot");
        }
        return new SlotOffer(offerId, slot.slotId(), interestId, slot, expiresAt, OfferState.PENDING);
    }

    public static SlotOffer create(String offerId, LiberatedSlot slot, Instant expiresAt, Clock clock) {
        return create(offerId, "unknown-interest", slot, expiresAt, clock);
    }

    public void accept(Clock clock) {
        if (state != OfferState.PENDING) {
            throw new IllegalStateException("Cannot accept offer in state " + state);
        }
        Instant now = clock.instant();
        if (!now.isBefore(expiresAt)) {
            throw new IllegalStateException("Offer expired: now=" + now + ", expiresAt=" + expiresAt);
        }
        if (slot.isRecovered()) {
            throw new IllegalStateException("Slot is recovered, offer cannot be accepted");
        }
        this.state = OfferState.ACCEPTED;
    }

    public void decline(Clock clock) {
        if (state != OfferState.PENDING) {
            throw new IllegalStateException("Cannot decline offer in state " + state);
        }
        this.state = OfferState.DECLINED;
    }

    public void expire(Clock clock) {
        if (state != OfferState.PENDING) {
            throw new IllegalStateException("Cannot expire offer in state " + state);
        }
        Instant now = Objects.requireNonNull(clock, "clock cannot be null").instant();
        if (now.isBefore(expiresAt)) {
            throw new IllegalArgumentException("Offer not expired: now=" + now + ", expiresAt=" + expiresAt);
        }
        this.state = OfferState.EXPIRED;
    }

    public void rejectExpired(Clock clock) {
        Instant now = clock.instant();
        if (now.isBefore(expiresAt)) {
            throw new IllegalArgumentException("Offer not expired: now=" + now + ", expiresAt=" + expiresAt);
        }
        if (state != OfferState.PENDING) {
            throw new IllegalStateException("Cannot expire offer in state " + state);
        }
        this.state = OfferState.EXPIRED;
    }

    public String offerId() {
        return offerId;
    }

    public String slotId() {
        return slotId;
    }

    public String interestId() {
        return interestId;
    }

    public LiberatedSlot slot() {
        return slot;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public OfferState state() {
        return state;
    }

    public boolean isPending() {
        return state == OfferState.PENDING;
    }

    public boolean isAccepted() {
        return state == OfferState.ACCEPTED;
    }

    public boolean isDeclined() {
        return state == OfferState.DECLINED;
    }

    public boolean isExpired() {
        return state == OfferState.EXPIRED;
    }

    public boolean isStillValidAt(Instant now) {
        return state == OfferState.PENDING && now.isBefore(expiresAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SlotOffer that = (SlotOffer) o;
        return offerId.equals(that.offerId);
    }

    @Override
    public int hashCode() {
        return offerId.hashCode();
    }

    @Override
    public String toString() {
        return "SlotOffer{" +
                "offerId='" + offerId + '\'' +
                ", slotId='" + slotId + '\'' +
                ", state=" + state +
                '}';
    }
}
