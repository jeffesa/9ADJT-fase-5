package com.fiap.vagacerta.infra.persistence.dynamodb;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DynamoDbPersistenceAdapterTest {

    @Test
    void saveAndFindRemainExplicitlyUnsupportedUntilDynamodbIsWired() {
        DynamoDbPersistenceAdapter adapter = new DynamoDbPersistenceAdapter("us-east-1", "VagaCertaTable");

        assertThrows(UnsupportedOperationException.class, () -> adapter.save("vaga-1", "payload"));
        assertThrows(UnsupportedOperationException.class, () -> adapter.find("vaga-1"));
    }

    @Test
    void constructorKeepsConfiguredRegionAndTableName() throws ReflectiveOperationException {
        DynamoDbPersistenceAdapter adapter = new DynamoDbPersistenceAdapter("us-east-1", "VagaCertaTable");

        assertEquals("us-east-1", field(adapter, "region"));
        assertEquals("VagaCertaTable", field(adapter, "tableName"));
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
