package com.fiap.vagacerta.application.port.in;

public interface ExpireOfferInPort {

    ExpireOfferOutput execute(ExpireOfferCommand command);

    record ExpireOfferCommand(
            String offerId
    ) {}

    record ExpireOfferOutput(
            String offerId,
            String state
    ) {}
}
