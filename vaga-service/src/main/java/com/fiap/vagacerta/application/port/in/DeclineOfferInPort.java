package com.fiap.vagacerta.application.port.in;

public interface DeclineOfferInPort {

    DeclineOfferOutput execute(DeclineOfferCommand command);

    record DeclineOfferCommand(
            String offerId,
            String actorId
    ) {}

    record DeclineOfferOutput(
            String offerId,
            String state
    ) {}
}
