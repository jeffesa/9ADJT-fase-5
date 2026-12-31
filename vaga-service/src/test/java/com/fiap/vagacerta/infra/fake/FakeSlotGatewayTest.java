package com.fiap.vagacerta.infra.fake;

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

class FakeSlotGatewayTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void saveAndFindById() {
        FakeSlotGateway gateway = new FakeSlotGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot slot = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        gateway.save(slot);

        assertTrue(gateway.findById("slot-1").isPresent());
        assertEquals("slot-1", gateway.findById("slot-1").get().slotId());
        assertEquals("AVAILABLE", gateway.findById("slot-1").get().state().name());
    }

    @Test
    void findMissingSlotReturnsEmpty() {
        FakeSlotGateway gateway = new FakeSlotGateway();
        assertFalse(gateway.findById("unknown").isPresent());
    }

    @Test
    void saveIsIdempotent() {
        FakeSlotGateway gateway = new FakeSlotGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        LiberatedSlot original = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        gateway.save(original);

        LiberatedSlot offered = LiberatedSlot.create("slot-1", unit, service, windows, clock);
        offered.offer(clock);
        gateway.save(offered);

        assertEquals("OFFERED", gateway.findById("slot-1").get().state().name());
        assertEquals(1, gateway.count());
    }

    @Test
    void countTracksNumberOfSlots() {
        FakeSlotGateway gateway = new FakeSlotGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        gateway.save(LiberatedSlot.create("slot-1", unit, service, windows, clock));
        gateway.save(LiberatedSlot.create("slot-2", unit, service, windows, clock));
        assertEquals(2, gateway.count());
    }
}