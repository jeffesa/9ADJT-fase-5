package com.fiap.vagacerta.application.service;

import com.fiap.vagacerta.application.port.out.AtomicOperation;
import com.fiap.vagacerta.application.port.out.EventPublisher;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.application.port.out.NotificationSender;
import com.fiap.vagacerta.application.port.out.OfferGateway;
import com.fiap.vagacerta.application.port.out.SlotGateway;
import com.fiap.vagacerta.domain.interest.WaitingInterest;
import com.fiap.vagacerta.domain.offer.SlotOffer;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import com.fiap.vagacerta.domain.shared.Window;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class MatchingService {
    private static final int CANDIDATE_LIMIT = 100;
    private final Clock clock;
    private final SlotGateway slotGateway;
    private final InterestGateway interestGateway;
    private final OfferGateway offerGateway;
    private final AtomicOperation atomicOperation;
    private final EventPublisher eventPublisher;
    private final NotificationSender notificationSender;

    public MatchingService(Clock clock, SlotGateway slotGateway, InterestGateway interestGateway,
                           OfferGateway offerGateway, AtomicOperation atomicOperation,
                           EventPublisher eventPublisher, NotificationSender notificationSender) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.slotGateway = Objects.requireNonNull(slotGateway, "slotGateway cannot be null");
        this.interestGateway = Objects.requireNonNull(interestGateway, "interestGateway cannot be null");
        this.offerGateway = Objects.requireNonNull(offerGateway, "offerGateway cannot be null");
        this.atomicOperation = Objects.requireNonNull(atomicOperation, "atomicOperation cannot be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher cannot be null");
        this.notificationSender = Objects.requireNonNull(notificationSender, "notificationSender cannot be null");
    }

    public SlotOffer offerNext(String slotId, Instant expiresAt) {
        return atomicOperation.execute(() -> {
            SlotOffer pending = offerGateway.findPendingBySlot(slotId).orElse(null);
            if (pending != null) {
                return pending;
            }
            LiberatedSlot slot = slotGateway.findById(slotId)
                    .orElseThrow(() -> new IllegalArgumentException("Slot not found: " + slotId));
            if (!slot.isAvailable()) {
                throw new IllegalStateException("Slot is not available: " + slotId);
            }
            Set<String> offeredInterestIds = offerGateway.findBySlot(slotId).stream()
                    .map(SlotOffer::interestId)
                    .collect(Collectors.toSet());
            List<WaitingInterest> candidates = interestGateway
                    .findCandidates(slot.unit().unitId(), slot.service().serviceCode(), slot.windows(), CANDIDATE_LIMIT)
                    .stream()
                    .filter(WaitingInterest::isWaiting)
                    .filter(candidate -> !offeredInterestIds.contains(candidate.interestId()))
                    .filter(candidate -> matches(slot, candidate))
                    .sorted(Comparator.comparing(WaitingInterest::createdAt)
                            .thenComparing(WaitingInterest::interestId))
                    .limit(CANDIDATE_LIMIT)
                    .toList();
            if (candidates.isEmpty()) {
                throw new IllegalStateException("No compatible interest found for slot: " + slotId);
            }
            WaitingInterest interest = candidates.get(0);
            String offerId = UUID.nameUUIDFromBytes((slotId + ":" + interest.interestId()).getBytes(StandardCharsets.UTF_8)).toString();
            if (offerGateway.findById(offerId).isPresent()) {
                throw new IllegalStateException("Offer already exists: " + offerId);
            }
            SlotOffer offer = SlotOffer.create(offerId, interest.interestId(), slot, expiresAt, clock);
            slot.offer(clock);
            interest.offer(clock);
            slotGateway.save(slot);
            interestGateway.save(interest);
            offerGateway.save(offer);
            publish(offer, "OFFER_CREATED");
            return offer;
        });
    }

    public SlotOffer expire(String offerId) {
        return atomicOperation.execute(() -> {
            SlotOffer offer = findOffer(offerId);
            if (!offer.isPending()) {
                return offer;
            }
            offer.expire(clock);
            restoreAfterPendingOffer(offer);
            offerGateway.save(offer);
            publish(offer, "OFFER_EXPIRED");
            return offer;
        });
    }

    public SlotOffer accept(String offerId) {
        return atomicOperation.execute(() -> {
            SlotOffer offer = findOffer(offerId);
            if (offer.isAccepted()) {
                return offer;
            }
            offer.accept(clock);
            LiberatedSlot slot = offer.slot();
            slot.recover(clock);
            slotGateway.save(slot);
            WaitingInterest interest = findInterest(offer);
            if (interest != null && interest.isOffered()) {
                interest.fulfill(clock);
                interestGateway.save(interest);
            }
            offerGateway.save(offer);
            publish(offer, "OFFER_ACCEPTED");
            return offer;
        });
    }

    public SlotOffer decline(String offerId) {
        return atomicOperation.execute(() -> {
            SlotOffer offer = findOffer(offerId);
            if (offer.isDeclined()) {
                return offer;
            }
            offer.decline(clock);
            restoreAfterPendingOffer(offer);
            offerGateway.save(offer);
            publish(offer, "OFFER_DECLINED");
            return offer;
        });
    }

    public SlotOffer reoffer(String slotId, Instant expiresAt) {
        return offerNext(slotId, expiresAt);
    }

    private SlotOffer findOffer(String offerId) {
        return offerGateway.findById(offerId)
                .orElseThrow(() -> new IllegalArgumentException("Offer not found: " + offerId));
    }

    private void restoreAfterPendingOffer(SlotOffer offer) {
        LiberatedSlot slot = offer.slot();
        if (slot.isOffered()) {
            slot.returnToAvailable(clock);
            slotGateway.save(slot);
        }
        WaitingInterest interest = findInterest(offer);
        if (interest != null && interest.isOffered()) {
            interest.returnToWaiting(clock);
            interestGateway.save(interest);
        }
    }

    private WaitingInterest findInterest(SlotOffer offer) {
        return interestGateway.findById(offer.interestId()).orElse(null);
    }

    private static boolean matches(LiberatedSlot slot, WaitingInterest interest) {
        if (!slot.unit().unitId().equals(interest.unit().unitId())
                || !slot.service().serviceCode().equals(interest.service().serviceCode())) {
            return false;
        }
        return slot.windows().stream().anyMatch(slotWindow -> interest.windows().stream()
                .anyMatch(interestWindow -> overlaps(slotWindow, interestWindow)));
    }

    private static boolean overlaps(Window first, Window second) {
        return first.start().isBefore(second.end()) && second.start().isBefore(first.end());
    }

    private void publish(SlotOffer offer, String eventType) {
        String payload = "{\"offerId\":\"" + offer.offerId() + "\",\"slotId\":\"" + offer.slotId() + "\"}";
        eventPublisher.publish(offer.offerId(), eventType, payload);
        notificationSender.send(offer.offerId(), payload);
    }
}
