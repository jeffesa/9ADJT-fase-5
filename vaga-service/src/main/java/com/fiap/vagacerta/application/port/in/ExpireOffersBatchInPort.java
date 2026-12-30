package com.fiap.vagacerta.application.port.in;

public interface ExpireOffersBatchInPort {

    ExpireOffersBatchOutput execute(ExpireOffersBatchCommand command);

    record ExpireOffersBatchCommand(int limit) {
    }

    record ExpireOffersBatchOutput(int processed) {
    }
}
