package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.DeclareInterestInPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.domain.interest.WaitingInterest;

import java.time.Clock;
import java.util.Objects;

public final class DeclareInterestUseCase implements DeclareInterestInPort {
    private final Clock clock;
    private final InterestGateway interestGateway;
    private final AuthenticationPort authenticationPort;

    public DeclareInterestUseCase(Clock clock, InterestGateway interestGateway) {
        this(clock, interestGateway, AuthenticationContext.ALLOW_ALL);
    }

    public DeclareInterestUseCase(Clock clock, InterestGateway interestGateway, AuthenticationPort authenticationPort) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.interestGateway = Objects.requireNonNull(interestGateway, "interestGateway cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public DeclareInterestOutput execute(DeclareInterestCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requirePatient(principal, "declare interest");
        AuthenticationContext.requireUnit(principal, command.unit().unitId(), "declare interest");
        WaitingInterest interest = WaitingInterest.create(command.interestId(), command.unit(), command.service(), command.windows(), clock);
        interestGateway.save(interest);
        return new DeclareInterestOutput(interest.interestId(), interest.state().name());
    }
}
