package com.fiap.vagacerta.application.port.in;

public interface DeclineOfferInPort {

    DeclineOfferOutput execute(DeclineOfferCommand command);

    record DeclineOfferCommand(
            String offerId
    ) {}

    record DeclineOfferOutput(
            String offerId,
            String state
    ) {}
}
