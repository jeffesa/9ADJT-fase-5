package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.OfferGateway;
import com.fiap.vagacerta.domain.offer.SlotOffer;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class FakeOfferGateway implements OfferGateway {

    private final Map<String, SlotOffer> offers = new ConcurrentHashMap<>();

    @Override
    public Optional<SlotOffer> findById(String offerId) {
        return Optional.ofNullable(offers.get(offerId));
    }

    @Override
    public List<SlotOffer> findBySlot(String slotId) {
        return offers.values().stream()
                .filter(offer -> offer.slotId().equals(slotId))
                .sorted(java.util.Comparator.comparing(SlotOffer::offerId))
                .toList();
    }

    @Override
    public Optional<SlotOffer> findPendingBySlot(String slotId) {
        return findBySlot(slotId).stream()
                .filter(SlotOffer::isPending)
                .findFirst();
    }

    @Override
    public void save(SlotOffer offer) {
        offers.put(offer.offerId(), offer);
    }

    @Override
    public List<SlotOffer> findExpiredByNow(Instant now, int limit) {
        return offers.values().stream()
                .filter(SlotOffer::isPending)
                .filter(offer -> !offer.expiresAt().isAfter(now))
                .sorted(java.util.Comparator.comparing(SlotOffer::expiresAt)
                        .thenComparing(SlotOffer::offerId))
                .limit(Math.min(limit, 100))
                .toList();
    }
}