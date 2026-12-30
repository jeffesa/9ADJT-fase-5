package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.DeclineOfferInPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class DeclineOfferUseCase implements DeclineOfferInPort {
    private final MatchingService matchingService;
    private final AuthenticationPort authenticationPort;

    public DeclineOfferUseCase(MatchingService matchingService) {
        this(matchingService, AuthenticationContext.ALLOW_ALL);
    }

    public DeclineOfferUseCase(MatchingService matchingService, AuthenticationPort authenticationPort) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public DeclineOfferOutput execute(DeclineOfferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requirePatientOrOperator(principal, "decline offer");
        SlotOffer offer = matchingService.decline(command.offerId());
        return new DeclineOfferOutput(offer.offerId(), offer.state().name());
    }
}
