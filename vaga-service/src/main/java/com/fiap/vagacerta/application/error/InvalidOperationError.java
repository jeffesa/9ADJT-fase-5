package com.fiap.vagacerta.application.error;

import java.util.Objects;

public final class InvalidOperationError implements ApplicationError {

    private final String detail;

    public InvalidOperationError(String detail) {
        this.detail = Objects.requireNonNull(detail, "detail cannot be null");
    }

    @Override
    public ErrorType type() {
        return ErrorType.INVALID_OPERATION;
    }

    @Override
    public String detail() {
        return detail;
    }
}
