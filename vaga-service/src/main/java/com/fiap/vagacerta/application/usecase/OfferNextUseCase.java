package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.OfferNextInPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class OfferNextUseCase implements OfferNextInPort {
    private final MatchingService matchingService;
    private final AuthenticationPort authenticationPort;

    public OfferNextUseCase(MatchingService matchingService) {
        this(matchingService, AuthenticationContext.ALLOW_ALL);
    }

    public OfferNextUseCase(MatchingService matchingService, AuthenticationPort authenticationPort) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public OfferNextOutput execute(OfferNextCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requireOperator(principal, "offer next");
        SlotOffer offer = matchingService.offerNext(command.slotId(), command.expiresAt());
        return new OfferNextOutput(offer.offerId(), offer.state().name());
    }
}
