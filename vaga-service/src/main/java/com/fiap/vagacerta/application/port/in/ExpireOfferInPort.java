package com.fiap.vagacerta.application.port.in;

public interface ExpireOfferInPort {

    ExpireOfferOutput execute(ExpireOfferCommand command);

    record ExpireOfferCommand(
            String offerId,
            String actorId
    ) {}

    record ExpireOfferOutput(
            String offerId,
            String state
    ) {}
}
