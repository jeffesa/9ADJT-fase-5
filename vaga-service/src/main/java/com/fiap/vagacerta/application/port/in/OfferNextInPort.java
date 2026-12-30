package com.fiap.vagacerta.application.port.in;

import java.time.Instant;

public interface OfferNextInPort {

    OfferNextOutput execute(OfferNextCommand command);

    record OfferNextCommand(
            String slotId,
            String unitId,
            String actorId,
            Instant expiresAt
    ) {}

    record OfferNextOutput(
            String offerId,
            String slotId,
            String unitId,
            String serviceId,
            Instant expiresAt,
            String state
    ) {}
}
