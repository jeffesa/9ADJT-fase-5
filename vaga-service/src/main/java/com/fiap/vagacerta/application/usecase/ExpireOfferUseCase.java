package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.ExpireOfferInPort;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class ExpireOfferUseCase implements ExpireOfferInPort {
    private final MatchingService matchingService;

    public ExpireOfferUseCase(MatchingService matchingService) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
    }

    @Override
    public ExpireOfferOutput execute(ExpireOfferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        SlotOffer offer = matchingService.expire(command.offerId());
        return new ExpireOfferOutput(offer.offerId(), offer.state().name());
    }
}
