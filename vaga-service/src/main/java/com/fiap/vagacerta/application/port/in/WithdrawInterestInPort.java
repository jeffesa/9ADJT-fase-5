package com.fiap.vagacerta.application.port.in;

public interface WithdrawInterestInPort {

    WithdrawInterestOutput execute(WithdrawInterestCommand command);

    record WithdrawInterestCommand(
            String interestId,
            String unitId,
            String actorId
    ) {}

    record WithdrawInterestOutput(
            String interestId,
            String state
    ) {}
}
