package com.fiap.vagacerta.application.service;

import com.fiap.vagacerta.application.port.out.OfferGateway;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

public final class OfferExpirationService {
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
        List<SlotOffer> expired = offerGateway.findExpiredByNow(clock.instant(), limit);
        int processed = 0;
        for (SlotOffer offer : expired) {
            if (offer.isPending()) {
                matchingService.expire(offer.offerId());
                processed++;
            }
        }
        return processed;
    }
}
