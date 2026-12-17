package com.fiap.vagacerta.infra.config;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;

@ApplicationScoped
public class ProdRegionConfiguration {

    void validateProdRegion(@Observes StartupEvent event) {
        Config config = ConfigProvider.getConfig();
        if (!"prod".equals(config.getOptionalValue("quarkus.profile", String.class).orElse(null))) {
            return;
        }

        final String region;
        try {
            region = config.getValue("quarkus.dynamodb.aws.region", String.class);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("AWS_REGION must be set for the prod profile", exception);
        }

        if (region == null || region.isBlank()) {
            throw new IllegalStateException("AWS_REGION must be set for the prod profile");
        }
    }
}
