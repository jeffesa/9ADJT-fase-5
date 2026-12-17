package com.fiap.vagacerta.domain;

public interface PersistencePort {

    void save(String entityId, String payload);

    String find(String entityId);
}
