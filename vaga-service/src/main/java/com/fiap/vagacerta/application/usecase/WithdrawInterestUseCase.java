package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.in.WithdrawInterestInPort;
import com.fiap.vagacerta.application.port.out.InterestGateway;

import java.util.Objects;

public final class WithdrawInterestUseCase implements WithdrawInterestInPort {
    private final InterestGateway interestGateway;
    private final AuthenticationPort authenticationPort;

    public WithdrawInterestUseCase(InterestGateway interestGateway) {
        this(interestGateway, AuthenticationContext.ALLOW_ALL);
    }

    public WithdrawInterestUseCase(InterestGateway interestGateway, AuthenticationPort authenticationPort) {
        this.interestGateway = Objects.requireNonNull(interestGateway, "interestGateway cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public WithdrawInterestOutput execute(WithdrawInterestCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requirePatient(principal, "withdraw interest");
        if (interestGateway.findById(command.interestId()).isEmpty()) {
            throw new IllegalArgumentException("Interest not found: " + command.interestId());
        }
        interestGateway.delete(command.interestId());
        return new WithdrawInterestOutput(command.interestId(), "WITHDRAWN");
    }
}
