package com.fiap.vagacerta.application.error;

import java.util.Objects;

public final class NotFoundError implements ApplicationError {

    private final String detail;

    public NotFoundError(String detail) {
        this.detail = Objects.requireNonNull(detail, "detail cannot be null");
    }

    @Override
    public ErrorType type() {
        return ErrorType.NOT_FOUND;
    }

    @Override
    public String detail() {
        return detail;
    }
}
