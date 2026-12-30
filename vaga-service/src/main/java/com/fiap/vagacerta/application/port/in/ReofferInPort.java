package com.fiap.vagacerta.application.port.in;

public interface ReofferInPort {

    ReofferOutput execute(ReofferCommand command);

    record ReofferCommand(
            String slotId,
            String unitId,
            String actorId
    ) {}

    record ReofferOutput(
            String slotId,
            String unitId,
            String state
    ) {}
}
