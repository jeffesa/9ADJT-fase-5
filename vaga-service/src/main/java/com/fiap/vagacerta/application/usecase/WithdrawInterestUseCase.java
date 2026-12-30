package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.in.WithdrawInterestInPort;
import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.domain.interest.WaitingInterest;

import java.util.Objects;

public final class WithdrawInterestUseCase implements WithdrawInterestInPort {
    private final InterestGateway interestGateway;
    private final AuthenticationPort authenticationPort;

    public WithdrawInterestUseCase(InterestGateway interestGateway, AuthenticationPort authenticationPort) {
        this.interestGateway = Objects.requireNonNull(interestGateway, "interestGateway cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public WithdrawInterestOutput execute(WithdrawInterestCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requirePatient(principal, "withdraw interest");
        WaitingInterest interest = interestGateway.findById(command.interestId())
                .orElseThrow(() -> new IllegalArgumentException("Interest not found: " + command.interestId()));
        AuthenticationContext.requireUnit(principal, interest.unit().unitId(), "withdraw interest");
        if (!principal.patientId().equals(interest.patientId())) {
            throw new IllegalStateException("Authorization denied for withdraw interest");
        }
        if (!interest.isWaiting()) {
            throw new IllegalStateException("Interest cannot be withdrawn in state " + interest.state());
        }
        interestGateway.delete(command.interestId());
        return new WithdrawInterestOutput(command.interestId(), "WITHDRAWN");
    }
}
