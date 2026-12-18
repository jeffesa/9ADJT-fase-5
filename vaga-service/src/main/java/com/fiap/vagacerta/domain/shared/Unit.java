package com.fiap.vagacerta.domain.shared;

import java.util.Objects;

public record Unit(
        String unitId,
        String name
) {

    public Unit {
        Objects.requireNonNull(unitId, "unitId cannot be null");
        Objects.requireNonNull(name, "name cannot be null");
        if (unitId.isBlank()) {
            throw new IllegalArgumentException("unitId cannot be blank");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }
    }
}
