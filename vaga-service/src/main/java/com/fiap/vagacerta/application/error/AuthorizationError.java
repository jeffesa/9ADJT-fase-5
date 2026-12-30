package com.fiap.vagacerta.application.error;

import java.util.Objects;

public final class AuthorizationError implements ApplicationError {

    private final String detail;

    public AuthorizationError(String detail) {
        this.detail = Objects.requireNonNull(detail, "detail cannot be null");
    }

    @Override
    public ErrorType type() {
        return ErrorType.AUTHORIZATION;
    }

    @Override
    public String detail() {
        return detail;
    }
}
