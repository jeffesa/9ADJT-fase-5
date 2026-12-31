package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.MetricsGateway;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FakeMetricsGatewayTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void queryReturnsZeroWhenNoSlots() {
        FakeSlotGateway slots = new FakeSlotGateway();
        FakeMetricsGateway metrics = new FakeMetricsGateway(slots);

        MetricsGateway.MetricsOutput output = metrics.query(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z"),
                null,
                100);

        assertEquals(0, output.liberatedSlotsCount());
        assertEquals(0, output.recoveredSlotsCount());
        assertNull(output.rate());
    }

    @Test
    void queryCountsLiberatedSlotsInRange() {
        FakeSlotGateway slots = new FakeSlotGateway();
        FakeMetricsGateway metrics = new FakeMetricsGateway(slots);

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot slot1 = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        LiberatedSlot slot2 = LiberatedSlot.create("slot-2", unit, service, windows, clock);
        slots.save(slot1);
        slots.save(slot2);

        MetricsGateway.MetricsOutput output = metrics.query(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z"),
                null,
                100);

        assertEquals(2, output.liberatedSlotsCount());
        assertEquals(0, output.recoveredSlotsCount());
        assertEquals(0.0, output.rate());
    }

    @Test
    void queryCountsRecoveredSlots() {
        FakeSlotGateway slots = new FakeSlotGateway();
        FakeMetricsGateway metrics = new FakeMetricsGateway(slots);

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot slot1 = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        LiberatedSlot slot2 = LiberatedSlot.create("slot-2", unit, service, windows, clock);
        slot1.offer(clock);
        slot1.recover(clock); // recovered at NOW
        slot2.offer(clock);
        slots.save(slot1);
        slots.save(slot2);

        MetricsGateway.MetricsOutput output = metrics.query(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z"),
                null,
                100);

        assertEquals(2, output.liberatedSlotsCount());
        assertEquals(1, output.recoveredSlotsCount());
        assertEquals(0.5, output.rate());
    }

    @Test
    void rateIsNullWhenNoSlotsLiberated() {
        FakeSlotGateway slots = new FakeSlotGateway();
        FakeMetricsGateway metrics = new FakeMetricsGateway(slots);

        MetricsGateway.MetricsOutput output = metrics.query(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z"),
                null,
                100);

        assertNull(output.rate());
    }

    @Test
    void paginationCursorWorks() {
        FakeSlotGateway slots = new FakeSlotGateway();
        FakeMetricsGateway metrics = new FakeMetricsGateway(slots);

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        for (int i = 0; i < 5; i++) {
            slots.save(LiberatedSlot.create("slot-" + i, unit, service, windows, clock));
        }

        MetricsGateway.MetricsOutput page1 = metrics.query(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z"),
                null,
                2);

        assertEquals(5, page1.liberatedSlotsCount()); // aggregate count, not page count
        assertTrue(page1.hasMore());
        assertNotNull(page1.cursor());

        MetricsGateway.MetricsOutput page2 = metrics.query(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z"),
                page1.cursor(),
                2);

        assertTrue(page2.hasMore());

        MetricsGateway.MetricsOutput page3 = metrics.query(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T23:59:59Z"),
                page2.cursor(),
                2);

        assertFalse(page3.hasMore());
    }

    @Test
    void queryRespectsTimeRange() {
        FakeSlotGateway slots = new FakeSlotGateway();
        FakeMetricsGateway metrics = new FakeMetricsGateway(slots);

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        slots.save(LiberatedSlot.create("slot-1", unit, service, windows, clock));
        slots.save(LiberatedSlot.create("slot-2", unit, service, windows, clock));

        MetricsGateway.MetricsOutput output = metrics.query(
                Instant.parse("2025-01-01T00:00:00Z"),
                Instant.parse("2025-06-01T00:00:00Z"),
                null,
                100);

        assertEquals(0, output.liberatedSlotsCount());
    }
}