package com.fiap.vagacerta.domain.shared;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SharedDomainTest {

    @Test
    void windowValidStartBeforeEnd() {
        Instant start = Instant.parse("2026-01-01T10:00:00Z");
        Instant end = Instant.parse("2026-01-01T11:00:00Z");
        Window window = new Window(start, end);
        assertEquals(start, window.start());
        assertEquals(end, window.end());
        assertEquals(60, window.durationMinutes());
    }

    @Test
    void windowNullStartThrows() {
        Instant end = Instant.parse("2026-01-01T11:00:00Z");
        assertThrows(NullPointerException.class, () -> new Window(null, end));
    }

    @Test
    void windowNullEndThrows() {
        Instant start = Instant.parse("2026-01-01T10:00:00Z");
        assertThrows(NullPointerException.class, () -> new Window(start, null));
    }

    @Test
    void windowEndEqualsStartThrows() {
        Instant instant = Instant.parse("2026-01-01T10:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new Window(instant, instant));
    }

    @Test
    void windowEndBeforeStartThrows() {
        Instant start = Instant.parse("2026-01-01T11:00:00Z");
        Instant end = Instant.parse("2026-01-01T10:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new Window(start, end));
    }

    @Test
    void windowContainsIntervalSemantics() {
        Instant start = Instant.parse("2026-01-01T10:00:00Z");
        Instant end = Instant.parse("2026-01-01T11:00:00Z");
        Window window = new Window(start, end);

        assertDoesNotThrow(() -> assertEquals(true, window.contains(start)));
        assertDoesNotThrow(() -> assertEquals(true, window.contains(Instant.parse("2026-01-01T10:30:00Z"))));
        assertDoesNotThrow(() -> assertEquals(true, window.contains(Instant.parse("2026-01-01T10:59:59Z"))));
        assertDoesNotThrow(() -> assertEquals(false, window.contains(end)));
        assertDoesNotThrow(() -> assertEquals(false, window.contains(Instant.parse("2026-01-01T09:59:59Z"))));
        assertDoesNotThrow(() -> assertEquals(false, window.contains(Instant.parse("2026-01-01T11:00:01Z"))));
    }

    @Test
    void unitValid() {
        Unit unit = new Unit("U001", "Unidade Teste");
        assertEquals("U001", unit.unitId());
        assertEquals("Unidade Teste", unit.name());
    }

    @Test
    void unitNullIdThrows() {
        assertThrows(NullPointerException.class, () -> new Unit(null, "Nome"));
    }

    @Test
    void unitBlankIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Unit("  ", "Nome"));
    }

    @Test
    void unitNullNameThrows() {
        assertThrows(NullPointerException.class, () -> new Unit("U001", null));
    }

    @Test
    void unitBlankNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Unit("U001", "  "));
    }

    @Test
    void serviceValid() {
        Service service = new Service("S001", "Serviço Teste");
        assertEquals("S001", service.serviceCode());
        assertEquals("Serviço Teste", service.name());
    }

    @Test
    void serviceNullCodeThrows() {
        assertThrows(NullPointerException.class, () -> new Service(null, "Nome"));
    }

    @Test
    void serviceBlankCodeThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Service("  ", "Nome"));
    }

    @Test
    void serviceNullNameThrows() {
        assertThrows(NullPointerException.class, () -> new Service("S001", null));
    }

    @Test
    void serviceBlankNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Service("S001", "  "));
    }
}
