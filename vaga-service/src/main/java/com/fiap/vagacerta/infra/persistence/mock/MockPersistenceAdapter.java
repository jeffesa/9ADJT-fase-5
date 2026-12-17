package com.fiap.vagacerta.infra.persistence.mock;

import com.fiap.vagacerta.domain.PersistencePort;

import java.util.HashMap;
import java.util.Map;

public class MockPersistenceAdapter implements PersistencePort {

    private final Map<String, String> storage = new HashMap<>();
    private final String tableName;

    public MockPersistenceAdapter() {
        this(null);
    }

    public MockPersistenceAdapter(String tableName) {
        this.tableName = tableName;
    }

    @Override
    public void save(String entityId, String payload) {
        storage.put(entityId, payload);
    }

    @Override
    public String find(String entityId) {
        return storage.get(entityId);
    }
}
