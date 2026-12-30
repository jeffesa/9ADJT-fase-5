package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.ExpireOffersBatchInPort;
import com.fiap.vagacerta.application.service.OfferExpirationService;

import java.util.Objects;

public final class ExpireOffersBatchUseCase implements ExpireOffersBatchInPort {
    private final OfferExpirationService expirationService;

    public ExpireOffersBatchUseCase(OfferExpirationService expirationService) {
        this.expirationService = Objects.requireNonNull(expirationService, "expirationService cannot be null");
    }

    @Override
    public ExpireOffersBatchOutput execute(ExpireOffersBatchCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        return new ExpireOffersBatchOutput(expirationService.expirePendingOffers(command.limit()));
    }
}
