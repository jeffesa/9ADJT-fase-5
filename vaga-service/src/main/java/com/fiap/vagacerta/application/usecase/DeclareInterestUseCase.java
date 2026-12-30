package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.DeclareInterestInPort;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.domain.interest.WaitingInterest;

import java.time.Clock;
import java.util.Objects;

public final class DeclareInterestUseCase implements DeclareInterestInPort {
    private final Clock clock;
    private final InterestGateway interestGateway;

    public DeclareInterestUseCase(Clock clock, InterestGateway interestGateway) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.interestGateway = Objects.requireNonNull(interestGateway, "interestGateway cannot be null");
    }

    @Override
    public DeclareInterestOutput execute(DeclareInterestCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        WaitingInterest interest = WaitingInterest.create(command.interestId(), command.unit(), command.service(), command.windows(), clock);
        interestGateway.save(interest);
        return new DeclareInterestOutput(interest.interestId(), interest.state().name());
    }
}
