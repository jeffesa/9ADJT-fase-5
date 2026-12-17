package com.fiap.vagacerta.infra.persistence.mock;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MockPersistenceAdapterTest {

    @Test
    void saveAndFindUseInMemoryStorage() {
        MockPersistenceAdapter adapter = new MockPersistenceAdapter("VagaCertaTable");

        adapter.save("vaga-1", "payload");

        assertEquals("payload", adapter.find("vaga-1"));
        assertNull(adapter.find("missing"));
    }

    @Test
    void constructorKeepsConfiguredTableName() throws ReflectiveOperationException {
        MockPersistenceAdapter adapter = new MockPersistenceAdapter("VagaCertaTable");

        assertEquals("VagaCertaTable", field(adapter, "tableName"));
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
