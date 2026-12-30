package com.fiap.vagacerta.application.port.in;

import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import java.util.List;

public interface CreateSlotInPort {

    CreateSlotOutput execute(CreateSlotCommand command);

    record CreateSlotCommand(
            String slotId,
            Unit unit,
            Service service,
            List<Window> windows
    ) {}

    record CreateSlotOutput(
            String slotId,
            String unitId,
            String serviceId,
            String state
    ) {}
}
