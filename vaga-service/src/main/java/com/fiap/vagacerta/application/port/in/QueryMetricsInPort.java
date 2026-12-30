package com.fiap.vagacerta.application.port.in;

import java.time.Instant;

public interface QueryMetricsInPort {

    QueryMetricsOutput execute(QueryMetricsCommand command);

    record QueryMetricsCommand(
            Instant from,
            Instant to,
            String cursor,
            int limit
    ) {
        public QueryMetricsCommand(Instant from, Instant to) {
            this(from, to, null, 100);
        }
    }

    record QueryMetricsOutput(
            long liberatedSlotsCount,
            long recoveredSlotsCount,
            Double rate,
            String cursor,
            boolean hasMore
    ) {}
}
