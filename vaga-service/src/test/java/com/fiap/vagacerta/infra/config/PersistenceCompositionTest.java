package com.fiap.vagacerta.infra.config;

import com.fiap.vagacerta.domain.PersistencePort;
import com.fiap.vagacerta.infra.persistence.dynamodb.DynamoDbPersistenceAdapter;
import com.fiap.vagacerta.infra.persistence.localstack.LocalStackPersistenceAdapter;
import com.fiap.vagacerta.infra.persistence.mock.MockPersistenceAdapter;
import io.smallrye.config.SmallRyeConfigBuilder;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class PersistenceCompositionTest {

    private static final String TABLE_NAME = "VagaCertaTable";
    private static final String LOG_LEVEL = "INFO";

    @Test
    void devProducerResolvesLocalstackWithEffectiveConfiguration() throws Exception {
        Config config = config(Map.of(
                "vaga.persistence.adapter", "localstack",
                "vaga.persistence.localstack.endpoint", "http://localhost:4566",
                "quarkus.dynamodb.aws.region", "us-east-1",
                "vaga.persistence.table-name", TABLE_NAME,
                "quarkus.log.level", LOG_LEVEL));

        PersistencePort adapter = new ServiceComposition().persistencePort(config);

        LocalStackPersistenceAdapter localstack = assertInstanceOf(LocalStackPersistenceAdapter.class, adapter);
        assertEquals("http://localhost:4566", field(localstack, "endpoint"));
        assertEquals(TABLE_NAME, field(localstack, "tableName"));
        assertEquals("us-east-1", config.getValue("quarkus.dynamodb.aws.region", String.class));
        assertEquals(LOG_LEVEL, config.getValue("quarkus.log.level", String.class));
    }

    @Test
    void testProducerResolvesMockWithEffectiveConfiguration() throws Exception {
        Config config = config(Map.of(
                "vaga.persistence.adapter", "mock",
                "vaga.persistence.table-name", TABLE_NAME,
                "quarkus.log.level", LOG_LEVEL));

        PersistencePort adapter = new ServiceComposition().persistencePort(config);

        MockPersistenceAdapter mock = assertInstanceOf(MockPersistenceAdapter.class, adapter);
        assertEquals(TABLE_NAME, field(mock, "tableName"));
        assertNull(config.getOptionalValue("vaga.persistence.localstack.endpoint", String.class).orElse(null));
        assertNull(config.getOptionalValue("quarkus.dynamodb.aws.region", String.class).orElse(null));
        assertEquals(LOG_LEVEL, config.getValue("quarkus.log.level", String.class));
    }

    @Test
    void prodProducerResolvesDynamodbWithEffectiveConfiguration() throws Exception {
        Config config = config(Map.of(
                "vaga.persistence.adapter", "dynamodb",
                "quarkus.dynamodb.aws.region", "us-east-1",
                "vaga.persistence.table-name", TABLE_NAME,
                "quarkus.log.level", LOG_LEVEL));

        PersistencePort adapter = new ServiceComposition().persistencePort(config);

        DynamoDbPersistenceAdapter dynamodb = assertInstanceOf(DynamoDbPersistenceAdapter.class, adapter);
        assertEquals("us-east-1", field(dynamodb, "region"));
        assertEquals(TABLE_NAME, field(dynamodb, "tableName"));
        assertNull(config.getOptionalValue("vaga.persistence.localstack.endpoint", String.class).orElse(null));
        assertEquals(LOG_LEVEL, config.getValue("quarkus.log.level", String.class));
    }

    private static Config config(Map<String, String> values) {
        return new SmallRyeConfigBuilder()
                .withSources(new InMemoryConfigSource(values))
                .build();
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static final class InMemoryConfigSource implements ConfigSource {
        private final Map<String, String> values;

        private InMemoryConfigSource(Map<String, String> values) {
            this.values = values;
        }

        @Override
        public Map<String, String> getProperties() {
            return values;
        }

        @Override
        public Set<String> getPropertyNames() {
            return values.keySet();
        }

        @Override
        public String getValue(String propertyName) {
            return values.get(propertyName);
        }

        @Override
        public String getName() {
            return "in-memory-test-config";
        }

        @Override
        public int getOrdinal() {
            return 1000;
        }
    }
}
