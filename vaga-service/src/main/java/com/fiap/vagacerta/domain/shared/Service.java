package com.fiap.vagacerta.domain.shared;

import java.util.Objects;

public record Service(
        String serviceCode,
        String name
) {

    public Service {
        Objects.requireNonNull(serviceCode, "serviceCode cannot be null");
        Objects.requireNonNull(name, "name cannot be null");
        if (serviceCode.isBlank()) {
            throw new IllegalArgumentException("serviceCode cannot be blank");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }
    }
}
