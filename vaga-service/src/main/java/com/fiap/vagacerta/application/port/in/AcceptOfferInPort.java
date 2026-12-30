package com.fiap.vagacerta.application.port.in;

public interface AcceptOfferInPort {

    AcceptOfferOutput execute(AcceptOfferCommand command);

    record AcceptOfferCommand(
            String offerId,
            String unitId,
            String actorId
    ) {}

    record AcceptOfferOutput(
            String offerId,
            String state
    ) {}
}
