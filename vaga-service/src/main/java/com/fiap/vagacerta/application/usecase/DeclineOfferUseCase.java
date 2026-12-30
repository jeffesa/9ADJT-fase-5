package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.DeclineOfferInPort;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class DeclineOfferUseCase implements DeclineOfferInPort {
    private final MatchingService matchingService;

    public DeclineOfferUseCase(MatchingService matchingService) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
    }

    @Override
    public DeclineOfferOutput execute(DeclineOfferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        SlotOffer offer = matchingService.decline(command.offerId());
        return new DeclineOfferOutput(offer.offerId(), offer.state().name());
    }
}
