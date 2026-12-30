package com.fiap.vagacerta.infra.config;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.out.AtomicOperation;
import com.fiap.vagacerta.application.port.out.EventPublisher;
import com.fiap.vagacerta.application.port.out.NotificationSender;
import com.fiap.vagacerta.domain.PersistencePort;
import com.fiap.vagacerta.infra.persistence.dynamodb.DynamoDbPersistenceAdapter;
import com.fiap.vagacerta.infra.persistence.localstack.LocalStackPersistenceAdapter;
import com.fiap.vagacerta.infra.persistence.mock.MockPersistenceAdapter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Default;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.Config;

import java.time.Clock;

@ApplicationScoped
public class ServiceComposition {

    @Produces
    @Default
    PersistencePort persistencePort(Config config) {
        String adapter = config.getValue("vaga.persistence.adapter", String.class);
        String tableName = config.getValue("vaga.persistence.table-name", String.class);
        String endpoint = config.getOptionalValue("vaga.persistence.localstack.endpoint", String.class)
                .orElse(null);
        String region = config.getOptionalValue("quarkus.dynamodb.aws.region", String.class)
                .orElse(null);

        return compose(adapter, endpoint, region, tableName);
    }

    public PersistencePort compose(String adapter) {
        return compose(adapter, null, null, null);
    }

    private PersistencePort compose(String adapter, String endpoint, String region, String tableName) {
        return switch (adapter) {
            case "mock" -> new MockPersistenceAdapter(tableName);
            case "localstack" -> new LocalStackPersistenceAdapter(endpoint, tableName);
            case "dynamodb" -> new DynamoDbPersistenceAdapter(region, tableName);
            default -> throw new IllegalArgumentException("Unknown persistence adapter: " + adapter);
        };
    }

    @Produces
    Clock clock() {
        return Clock.systemUTC();
    }

    @Produces
    AtomicOperation atomicOperation() {
        return new AtomicOperation() {
            @Override
            public synchronized <T> T execute(java.util.function.Supplier<T> work) {
                return work.get();
            }
        };
    }

    @Produces
    EventPublisher eventPublisher() {
        return (eventId, eventType, payload) -> {
        };
    }

    @Produces
    NotificationSender notificationSender() {
        return (notificationId, payload) -> {
        };
    }

    @Produces
    AuthenticationPort authenticationPort() {
        return () -> new Principal("unknown-patient", "unknown-actor", "unknown-unit", false, false);
    }
}
