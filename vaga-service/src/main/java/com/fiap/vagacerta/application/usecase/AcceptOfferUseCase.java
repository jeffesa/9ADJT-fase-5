package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AcceptOfferInPort;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class AcceptOfferUseCase implements AcceptOfferInPort {
    private final MatchingService matchingService;

    public AcceptOfferUseCase(MatchingService matchingService) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
    }

    @Override
    public AcceptOfferOutput execute(AcceptOfferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        SlotOffer offer = matchingService.accept(command.offerId());
        return new AcceptOfferOutput(offer.offerId(), offer.state().name());
    }
}
