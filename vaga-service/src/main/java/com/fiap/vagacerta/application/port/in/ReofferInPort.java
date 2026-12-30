package com.fiap.vagacerta.application.port.in;

public interface ReofferInPort {

    ReofferOutput execute(ReofferCommand command);

    record ReofferCommand(
            String slotId
    ) {}

    record ReofferOutput(
            String slotId,
            String state
    ) {}
}
