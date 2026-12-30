package com.fiap.vagacerta.application.error;

import java.util.Objects;

public final class StateConflictError implements ApplicationError {

    private final String detail;

    public StateConflictError(String detail) {
        this.detail = Objects.requireNonNull(detail, "detail cannot be null");
    }

    @Override
    public ErrorType type() {
        return ErrorType.STATE_CONFLICT;
    }

    @Override
    public String detail() {
        return detail;
    }
}
