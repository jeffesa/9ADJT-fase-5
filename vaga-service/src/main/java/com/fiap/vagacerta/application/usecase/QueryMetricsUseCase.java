package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.in.QueryMetricsInPort;
import com.fiap.vagacerta.application.port.out.MetricsGateway;

import java.util.Objects;

public final class QueryMetricsUseCase implements QueryMetricsInPort {
    private final MetricsGateway metricsGateway;
    private final AuthenticationPort authenticationPort;

    public QueryMetricsUseCase(MetricsGateway metricsGateway) {
        this(metricsGateway, AuthenticationContext.ALLOW_ALL);
    }

    public QueryMetricsUseCase(MetricsGateway metricsGateway, AuthenticationPort authenticationPort) {
        this.metricsGateway = Objects.requireNonNull(metricsGateway, "metricsGateway cannot be null");
        this.authenticationPort = Objects.requireNonNull(authenticationPort, "authenticationPort cannot be null");
    }

    @Override
    public QueryMetricsOutput execute(QueryMetricsCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Principal principal = AuthenticationContext.resolve(authenticationPort);
        AuthenticationContext.requireOperator(principal, "query metrics");
        if (command.from() == null || command.to() == null || command.to().isBefore(command.from())) {
            throw new IllegalArgumentException("Metrics range is invalid");
        }
        MetricsGateway.MetricsOutput output = metricsGateway.query(command.from(), command.to(), null, 100);
        return new QueryMetricsOutput(output.liberatedSlotsCount(), output.recoveredSlotsCount(), output.rate(), output.cursor(), output.hasMore());
    }
}
