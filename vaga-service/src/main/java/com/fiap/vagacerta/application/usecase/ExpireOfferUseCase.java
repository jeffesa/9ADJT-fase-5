package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.ExpireOfferInPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.util.Objects;

public final class ExpireOfferUseCase implements ExpireOfferInPort {
    private final MatchingService matchingService;
    private final AuthenticationPort authenticationPort;

    public ExpireOfferUseCase(MatchingService matchingService) {
        this(matchingService, AuthenticationContext.ALLOW_ALL);
    }

    public ExpireOfferUseCase(MatchingService matchingService, AuthenticationPort authenticationPort) {
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public ExpireOfferOutput execute(ExpireOfferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requireOperator(principal, "expire offer");
        SlotOffer offer = matchingService.expire(command.offerId());
        return new ExpireOfferOutput(offer.offerId(), offer.state().name());
    }
}
