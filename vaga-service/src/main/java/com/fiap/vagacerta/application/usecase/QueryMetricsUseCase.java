package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.QueryMetricsInPort;
import com.fiap.vagacerta.application.port.out.MetricsGateway;

import java.util.Objects;

public final class QueryMetricsUseCase implements QueryMetricsInPort {
    private final MetricsGateway metricsGateway;

    public QueryMetricsUseCase(MetricsGateway metricsGateway) {
        this.metricsGateway = Objects.requireNonNull(metricsGateway, "metricsGateway cannot be null");
    }

    @Override
    public QueryMetricsOutput execute(QueryMetricsCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        if (command.from() == null || command.to() == null || command.to().isBefore(command.from())) {
            throw new IllegalArgumentException("Metrics range is invalid");
        }
        MetricsGateway.MetricsOutput output = metricsGateway.query(command.from(), command.to(), null, 100);
        return new QueryMetricsOutput(output.liberatedSlotsCount(), output.recoveredSlotsCount(), output.rate(), output.cursor(), output.hasMore());
    }
}
