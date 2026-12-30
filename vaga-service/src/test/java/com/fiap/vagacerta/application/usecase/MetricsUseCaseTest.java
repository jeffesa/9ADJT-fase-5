package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;
import com.fiap.vagacerta.application.port.out.MetricsGateway;
import com.fiap.vagacerta.application.port.in.QueryMetricsInPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetricsUseCaseTest {
    private static final Instant FROM = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-01-01T23:59:59Z");

    @Test
    void propagatesMetricsPageAndRequestsOneHundredItems() {
        FakeMetricsGateway gateway = new FakeMetricsGateway(
                new MetricsGateway.MetricsOutput(7, 3, 0.75, "next-page", true));

        QueryMetricsInPort.QueryMetricsOutput output = new QueryMetricsUseCase(gateway, () -> new Principal("operator-patient", "operator", "unit-1", false, true))
                .execute(new QueryMetricsInPort.QueryMetricsCommand(FROM, TO));

        assertEquals(FROM, gateway.from);
        assertEquals(TO, gateway.to);
        assertEquals(null, gateway.cursor);
        assertEquals(100, gateway.limit);
        assertEquals(7, output.liberatedSlotsCount());
        assertEquals(3, output.recoveredSlotsCount());
        assertEquals(0.75, output.rate());
        assertEquals("next-page", output.cursor());
        assertTrue(output.hasMore());
    }

    @Test
    void preservesRateWhenNoSlotsWereLiberated() {
        FakeMetricsGateway gateway = new FakeMetricsGateway(
                new MetricsGateway.MetricsOutput(0, 0, null, null, false));

        QueryMetricsInPort.QueryMetricsOutput output = new QueryMetricsUseCase(gateway, () -> new Principal("operator-patient", "operator", "unit-1", false, true))
                .execute(new QueryMetricsInPort.QueryMetricsCommand(FROM, TO));

        assertEquals(0, output.liberatedSlotsCount());
        assertEquals(0, output.recoveredSlotsCount());
        assertEquals(null, output.rate());
        assertFalse(output.hasMore());
    }

    @Test
    void forwardsMetricsCursorAndPageLimit() {
        FakeMetricsGateway gateway = new FakeMetricsGateway(
                new MetricsGateway.MetricsOutput(10, 4, 0.4, "next-page", true));

        QueryMetricsInPort.QueryMetricsOutput output = new QueryMetricsUseCase(gateway,
                () -> new Principal("operator-patient", "operator", "unit-1", false, true))
                .execute(new QueryMetricsInPort.QueryMetricsCommand(FROM, TO, "current-page", 25));

        assertEquals("current-page", gateway.cursor);
        assertEquals(25, gateway.limit);
        assertEquals("next-page", output.cursor());
        assertTrue(output.hasMore());
    }

    private static final class FakeMetricsGateway implements MetricsGateway {
        private final MetricsOutput output;
        private Instant from;
        private Instant to;
        private String cursor;
        private int limit;

        private FakeMetricsGateway(MetricsOutput output) {
            this.output = output;
        }

        @Override
        public MetricsOutput query(Instant from, Instant to, String cursor, int limit) {
            this.from = from;
            this.to = to;
            this.cursor = cursor;
            this.limit = limit;
            return output;
        }
    }
}
