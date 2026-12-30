package com.fiap.vagacerta.application.port.in;

public interface AcceptOfferInPort {

    AcceptOfferOutput execute(AcceptOfferCommand command);

    record AcceptOfferCommand(
            String offerId
    ) {}

    record AcceptOfferOutput(
            String offerId,
            String state
    ) {}
}
