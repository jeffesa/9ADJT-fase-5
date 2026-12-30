package com.fiap.vagacerta.application.port.in;

import java.time.Instant;

public interface QueryMetricsInPort {

    QueryMetricsOutput execute(QueryMetricsCommand command);

    record QueryMetricsCommand(
            String unitId,
            String actorId,
            Instant from,
            Instant to
    ) {}

    record QueryMetricsOutput(
            long liberatedSlotsCount,
            long recoveredSlotsCount,
            double rate,
            String cursor,
            boolean hasMore
    ) {}
}
