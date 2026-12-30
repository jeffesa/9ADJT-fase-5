package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AcceptOfferInPort;
import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class AcceptOfferUseCase implements AcceptOfferInPort {
    private final MatchingService matchingService;
    private final AuthenticationPort authenticationPort;

    public AcceptOfferUseCase(MatchingService matchingService) {
        this(matchingService, AuthenticationContext.ALLOW_ALL);
    }

    public AcceptOfferUseCase(MatchingService matchingService, AuthenticationPort authenticationPort) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public AcceptOfferOutput execute(AcceptOfferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requirePatientOrOperator(principal, "accept offer");
        SlotOffer offer = matchingService.accept(command.offerId());
        return new AcceptOfferOutput(offer.offerId(), offer.state().name());
    }
}
