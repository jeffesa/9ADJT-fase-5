package com.fiap.vagacerta.application.usecase;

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

    public ReofferUseCase(Clock clock, MatchingService matchingService) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.matchingService = Objects.requireNonNull(matchingService, "matchingService cannot be null");
    }

    @Override
    public ReofferOutput execute(ReofferCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        SlotOffer offer = matchingService.reoffer(command.slotId(), clock.instant().plus(OFFER_WINDOW));
        return new ReofferOutput(offer.slotId(), offer.state().name());
    }
}
