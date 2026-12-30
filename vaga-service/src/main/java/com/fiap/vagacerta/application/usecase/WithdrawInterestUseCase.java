package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.WithdrawInterestInPort;
import com.fiap.vagacerta.application.port.out.InterestGateway;

import java.util.Objects;

public final class WithdrawInterestUseCase implements WithdrawInterestInPort {
    private final InterestGateway interestGateway;

    public WithdrawInterestUseCase(InterestGateway interestGateway) {
        this.interestGateway = Objects.requireNonNull(interestGateway, "interestGateway cannot be null");
    }

    @Override
    public WithdrawInterestOutput execute(WithdrawInterestCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        if (interestGateway.findById(command.interestId()).isEmpty()) {
            throw new IllegalArgumentException("Interest not found: " + command.interestId());
        }
        interestGateway.delete(command.interestId());
        return new WithdrawInterestOutput(command.interestId(), "WITHDRAWN");
    }
}
