package com.fiap.vagacerta.infra.persistence.localstack;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalStackPersistenceAdapterTest {

    @Test
    void saveAndFindRemainExplicitlyUnsupportedUntilLocalstackIsWired() {
        LocalStackPersistenceAdapter adapter = new LocalStackPersistenceAdapter(
                "http://localhost:4566", "VagaCertaTable");

        assertThrows(UnsupportedOperationException.class, () -> adapter.save("vaga-1", "payload"));
        assertThrows(UnsupportedOperationException.class, () -> adapter.find("vaga-1"));
    }

    @Test
    void constructorKeepsConfiguredEndpointAndTableName() throws ReflectiveOperationException {
        LocalStackPersistenceAdapter adapter = new LocalStackPersistenceAdapter(
                "http://localhost:4566", "VagaCertaTable");

        assertEquals("http://localhost:4566", field(adapter, "endpoint"));
        assertEquals("VagaCertaTable", field(adapter, "tableName"));
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
