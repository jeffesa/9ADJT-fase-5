package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.CreateSlotInPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.out.SlotGateway;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;

import java.time.Clock;
import java.util.Objects;

public final class CreateSlotUseCase implements CreateSlotInPort {
    private final Clock clock;
    private final SlotGateway slotGateway;
    private final AuthenticationPort authenticationPort;

    public CreateSlotUseCase(Clock clock, SlotGateway slotGateway) {
        this(clock, slotGateway, AuthenticationContext.ALLOW_ALL);
    }

    public CreateSlotUseCase(Clock clock, SlotGateway slotGateway, AuthenticationPort authenticationPort) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.slotGateway = Objects.requireNonNull(slotGateway, "slotGateway cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public CreateSlotOutput execute(CreateSlotCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requireOperator(principal, "create slot");
        AuthenticationContext.requireUnit(principal, command.unit().unitId(), "create slot");
        LiberatedSlot slot = LiberatedSlot.create(command.slotId(), command.unit(), command.service(), command.windows(), clock);
        slotGateway.save(slot);
        return new CreateSlotOutput(slot.slotId(), slot.state().name());
    }
}
