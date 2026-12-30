package com.fiap.vagacerta.application.port.in;

import java.time.Instant;

public interface OfferNextInPort {

    OfferNextOutput execute(OfferNextCommand command);

    record OfferNextCommand(
            String slotId,
            Instant expiresAt
    ) {}

    record OfferNextOutput(
            String offerId,
            String state
    ) {}
}
