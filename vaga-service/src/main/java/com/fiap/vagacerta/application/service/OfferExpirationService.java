package com.fiap.vagacerta.application.service;

import com.fiap.vagacerta.application.port.out.OfferGateway;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class OfferExpirationService {
    private static final Duration OFFER_WINDOW = Duration.ofMinutes(5);
    private final Clock clock;
    private final OfferGateway offerGateway;
    private final MatchingService matchingService;

    public OfferExpirationService(Clock clock, OfferGateway offerGateway, MatchingService matchingService) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.offerGateway = Objects.requireNonNull(offerGateway, "offerGateway cannot be null");
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
    }

    public int expirePendingOffers(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be positive");
        }
        Instant now = clock.instant();
        List<SlotOffer> expired = offerGateway.findExpiredByNow(now, limit);
        Set<String> processedSlots = new HashSet<>();
        int processed = 0;
        for (SlotOffer offer : expired) {
            if (!offer.isPending() || !processedSlots.add(offer.slotId())) {
                continue;
            }
            matchingService.expireAndReofferInternal(offer.offerId(), now.plus(OFFER_WINDOW));
            processed++;
        }
        return processed;
    }
}
