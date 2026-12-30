package com.fiap.vagacerta.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MetricsGateway {

    MetricsOutput query(Instant from, Instant to, String cursor, int limit);

    record MetricsOutput(
            long liberatedSlotsCount,
            long recoveredSlotsCount,
            Double rate,
            String cursor,
            boolean hasMore
    ) {}
}
