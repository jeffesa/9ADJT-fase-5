package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.OfferNextInPort;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class OfferNextUseCase implements OfferNextInPort {
    private final MatchingService matchingService;

    public OfferNextUseCase(MatchingService matchingService) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
    }

    @Override
    public OfferNextOutput execute(OfferNextCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        SlotOffer offer = matchingService.offerNext(command.slotId(), command.expiresAt());
        return new OfferNextOutput(offer.offerId(), offer.state().name());
    }
}
