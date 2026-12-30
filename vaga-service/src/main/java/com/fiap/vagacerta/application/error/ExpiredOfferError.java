package com.fiap.vagacerta.application.error;

import java.util.Objects;

public final class ExpiredOfferError implements ApplicationError {

    private final String detail;

    public ExpiredOfferError(String detail) {
        this.detail = Objects.requireNonNull(detail, "detail cannot be null");
    }

    @Override
    public ErrorType type() {
        return ErrorType.EXPIRED_OFFER;
    }

    @Override
    public String detail() {
        return detail;
    }
}
