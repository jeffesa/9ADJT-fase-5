package com.fiap.vagacerta.infra.persistence.localstack;

import com.fiap.vagacerta.domain.PersistencePort;

public class LocalStackPersistenceAdapter implements PersistencePort {

    private final String endpoint;
    private final String tableName;

    public LocalStackPersistenceAdapter(String endpoint) {
        this(endpoint, null);
    }

    public LocalStackPersistenceAdapter(String endpoint, String tableName) {
        this.endpoint = endpoint;
        this.tableName = tableName;
    }

    @Override
    public void save(String entityId, String payload) {
        throw new UnsupportedOperationException("LocalStack persistence adapter is not wired yet");
    }

    @Override
    public String find(String entityId) {
        throw new UnsupportedOperationException("LocalStack persistence adapter is not wired yet");
    }
}
