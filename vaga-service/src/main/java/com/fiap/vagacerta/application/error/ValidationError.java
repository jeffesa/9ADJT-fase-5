package com.fiap.vagacerta.application.error;

import java.util.Objects;

public final class ValidationError implements ApplicationError {

    private final String detail;

    public ValidationError(String detail) {
        this.detail = Objects.requireNonNull(detail, "detail cannot be null");
    }

    @Override
    public ErrorType type() {
        return ErrorType.VALIDATION;
    }

    @Override
    public String detail() {
        return detail;
    }
}
