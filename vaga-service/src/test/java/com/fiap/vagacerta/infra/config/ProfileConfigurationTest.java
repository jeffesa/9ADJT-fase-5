package com.fiap.vagacerta.infra.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ProfileConfigurationTest {

    private static Properties loadProperties(String name) throws IOException {
        Properties props = new Properties();
        try (InputStream is = ProfileConfigurationTest.class.getClassLoader().getResourceAsStream(name)) {
            if (is == null) {
                throw new IOException("Resource not found: " + name);
            }
            props.load(is);
        }
        return props;
    }

    @Test
    void devProfilePropertiesShouldContainLocalstackAdapter() throws IOException {
        Properties props = loadProperties("application-dev.properties");
        assertEquals("localstack", props.getProperty("vaga.persistence.adapter"), "Dev profile should use localstack adapter");
        assertEquals("us-east-1", props.getProperty("quarkus.dynamodb.aws.region"), "Dev profile should use us-east-1");
        assertEquals("http://localhost:4566", props.getProperty("vaga.persistence.localstack.endpoint"), "Dev profile should use the LocalStack endpoint");
    }

    @Test
    void testProfilePropertiesShouldContainMockAdapter() throws IOException {
        Properties props = loadProperties("application-test.properties");
        assertEquals("mock", props.getProperty("vaga.persistence.adapter"), "Test profile should use mock adapter");
        assertFalse(props.containsKey("quarkus.dynamodb.aws.region"), "Test profile should not require an AWS region");
        assertFalse(props.containsKey("vaga.persistence.localstack.endpoint"), "Test profile should not configure an AWS endpoint");
    }

    @Test
    void prodProfilePropertiesShouldContainDynamoDbAdapter() throws IOException {
        Properties props = loadProperties("application-prod.properties");
        assertEquals("dynamodb", props.getProperty("vaga.persistence.adapter"), "Prod profile should use dynamodb adapter");
        assertEquals("${AWS_REGION}", props.getProperty("quarkus.dynamodb.aws.region"), "Prod profile should require AWS_REGION");
        assertFalse(props.containsKey("vaga.persistence.localstack.endpoint"), "Prod profile should not configure a LocalStack endpoint");
    }

    @Test
    void basePropertiesShouldContainMockAdapterAndTableContract() throws IOException {
        Properties props = loadProperties("application.properties");
        assertEquals("mock", props.getProperty("vaga.persistence.adapter"),
                "Base application.properties should default to the mock adapter");
        assertEquals("VagaCertaTable", props.getProperty("vaga.persistence.table-name"),
                "Base application.properties should define the persistence table");
    }

    @Test
    void allFourApplicationPropertiesFilesShouldExist() throws IOException {
        loadProperties("application.properties");
        loadProperties("application-dev.properties");
        loadProperties("application-test.properties");
        loadProperties("application-prod.properties");
    }
}
