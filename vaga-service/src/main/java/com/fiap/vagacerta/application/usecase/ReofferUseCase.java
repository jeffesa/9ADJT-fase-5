package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.in.ReofferInPort;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.domain.offer.SlotOffer;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

public final class ReofferUseCase implements ReofferInPort {
    private static final Duration OFFER_WINDOW = Duration.ofMinutes(5);
    private final Clock clock;
    private final MatchingService matchingService;
    private final AuthenticationPort authenticationPort;

    public ReofferUseCase(Clock clock, MatchingService matchingService) {
        this(clock, matchingService, AuthenticationContext.ALLOW_ALL);
    }

    public ReofferUseCase(Clock clock, MatchingService matchingService, AuthenticationPort authenticationPort) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public ReofferOutput execute(ReofferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requireOperator(principal, "reoffer");
        SlotOffer offer = matchingService.reoffer(command.slotId(), clock.instant().plus(OFFER_WINDOW));
        return new ReofferOutput(offer.slotId(), offer.state().name());
    }
}
