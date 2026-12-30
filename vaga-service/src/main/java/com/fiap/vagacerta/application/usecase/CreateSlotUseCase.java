package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.CreateSlotInPort;
import com.fiap.vagacerta.application.port.out.SlotGateway;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;

import java.time.Clock;
import java.util.Objects;

public final class CreateSlotUseCase implements CreateSlotInPort {
    private final Clock clock;
    private final SlotGateway slotGateway;

    public CreateSlotUseCase(Clock clock, SlotGateway slotGateway) {
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.slotGateway = Objects.requireNonNull(slotGateway, "slotGateway cannot be null");
    }

    @Override
    public CreateSlotOutput execute(CreateSlotCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        LiberatedSlot slot = LiberatedSlot.create(command.slotId(), command.unit(), command.service(), command.windows(), clock);
        slotGateway.save(slot);
        return new CreateSlotOutput(slot.slotId(), slot.state().name());
    }
}
