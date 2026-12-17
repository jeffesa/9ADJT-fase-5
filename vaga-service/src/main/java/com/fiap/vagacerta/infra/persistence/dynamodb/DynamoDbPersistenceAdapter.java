package com.fiap.vagacerta.infra.persistence.dynamodb;

import com.fiap.vagacerta.domain.PersistencePort;

public class DynamoDbPersistenceAdapter implements PersistencePort {

    private final String region;
    private final String tableName;

    public DynamoDbPersistenceAdapter(String region) {
        this(region, null);
    }

    public DynamoDbPersistenceAdapter(String region, String tableName) {
        this.region = region;
        this.tableName = tableName;
    }

    @Override
    public void save(String entityId, String payload) {
        throw new UnsupportedOperationException("DynamoDB persistence adapter is not wired yet");
    }

    @Override
    public String find(String entityId) {
        throw new UnsupportedOperationException("DynamoDB persistence adapter is not wired yet");
    }
}
