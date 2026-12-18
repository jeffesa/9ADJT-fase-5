package com.fiap.vagacerta.domain.slot;

import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import com.fiap.vagacerta.domain.shared.test.TestClock;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiberatedSlotDomainTest {

    private static final Instant BASE_TIME = Instant.parse("2026-01-01T10:00:00Z");

    private static TestClock fixedClock() {
        return TestClock.at(BASE_TIME);
    }

    private static List<Window> twoWindows() {
        return Arrays.asList(
                new Window(Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T12:00:00Z")),
                new Window(Instant.parse("2026-01-01T13:00:00Z"), Instant.parse("2026-01-01T15:00:00Z"))
        );
    }

    private static List<Window> fiveWindows() {
        return Arrays.asList(
                new Window(Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T11:00:00Z")),
                new Window(Instant.parse("2026-01-01T11:00:00Z"), Instant.parse("2026-01-01T12:00:00Z")),
                new Window(Instant.parse("2026-01-01T12:00:00Z"), Instant.parse("2026-01-01T13:00:00Z")),
                new Window(Instant.parse("2026-01-01T13:00:00Z"), Instant.parse("2026-01-01T14:00:00Z")),
                new Window(Instant.parse("2026-01-01T14:00:00Z"), Instant.parse("2026-01-01T15:00:00Z"))
        );
    }

    private static List<Window> sixWindows() {
        List<Window> windows = new java.util.ArrayList<>();
        for (int i = 0; i < 6; i++) {
            windows.add(new Window(Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T12:00:00Z")));
        }
        return windows;
    }

    private static List<Window> oneWindow() {
        return Collections.singletonList(new Window(Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T12:00:00Z")));
    }

    private LiberatedSlot createSlot() {
        Unit unit = new Unit("U001", "Unidade Teste");
        Service service = new Service("S001", "Serviço Teste");
        return LiberatedSlot.create("slot-1", unit, service, oneWindow(), fixedClock());
    }

    @Test
    void createSlotWithNullIdThrows() {
        assertThrows(NullPointerException.class, () -> LiberatedSlot.create(null, new Unit("U001", "Unidade"), new Service("S001", "Serviço"), oneWindow(), fixedClock()));
    }

    @Test
    void createSlotWithNullUnitThrows() {
        assertThrows(NullPointerException.class, () -> LiberatedSlot.create("slot-1", null, new Service("S001", "Serviço"), oneWindow(), fixedClock()));
    }

    @Test
    void createSlotWithNullServiceThrows() {
        assertThrows(NullPointerException.class, () -> LiberatedSlot.create("slot-1", new Unit("U001", "Unidade"), null, oneWindow(), fixedClock()));
    }

    @Test
    void createSlotWithNullWindowThrows() {
        assertThrows(NullPointerException.class, () -> LiberatedSlot.create("slot-1", new Unit("U001", "Unidade"), new Service("S001", "Serviços"), null, fixedClock()));
    }

    @Test
    void createSlotWithNullClockThrows() {
        assertThrows(NullPointerException.class, () -> LiberatedSlot.create("slot-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), oneWindow(), null));
    }

    @Test
    void createSlotCopiesWindowsAndExposesUnmodifiableView() {
        List<Window> source = new ArrayList<>(oneWindow());
        LiberatedSlot slot = LiberatedSlot.create("slot-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), source, fixedClock());
        Window originalWindow = source.get(0);
        source.set(0, new Window(Instant.parse("2026-01-01T16:00:00Z"), Instant.parse("2026-01-01T17:00:00Z")));

        assertEquals(List.of(originalWindow), slot.windows());
        assertThrows(UnsupportedOperationException.class, () -> slot.windows().clear());
        assertEquals(List.of(originalWindow), slot.windows());
    }

    @Test
    void createSlotWithNullWindowElementThrows() {
        assertThrows(NullPointerException.class, () -> LiberatedSlot.create("slot-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), Arrays.asList((Window) null), fixedClock()));
    }
    @Test
    void createSlotWithMoreThan5WindowsThrows() {
        assertThrows(IllegalArgumentException.class, () -> LiberatedSlot.create("slot-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), sixWindows(), fixedClock()));
    }

    @Test
    void createSlotWithZeroWindowsThrows() {
        assertThrows(IllegalArgumentException.class, () -> LiberatedSlot.create("slot-1", new Unit("U001", "Unidade"), new Service("S001", "Serviços"), Collections.emptyList(), fixedClock()));
    }

    @Test
    void newSlotIsAvailable() {
        LiberatedSlot slot = createSlot();
        assertTrue(slot.isAvailable());
        assertEquals(SlotState.AVAILABLE, slot.state());
    }

    @Test
    void offerMovesToOffered() {
        LiberatedSlot slot = createSlot();
        slot.offer(fixedClock());
        assertTrue(slot.isOffered());
        assertEquals(SlotState.OFFERED, slot.state());
    }

    @Test
    void offerTwiceThrows() {
        LiberatedSlot slot = createSlot();
        slot.offer(fixedClock());
        assertThrows(IllegalStateException.class, () -> slot.offer(fixedClock()));
    }

    @Test
    void recoverFromOfferedMovesToRecovered() {
        LiberatedSlot slot = createSlot();
        slot.offer(fixedClock());
        slot.recover(fixedClock());
        assertTrue(slot.isRecovered());
        assertEquals(SlotState.RECOVERED, slot.state());
    }

    @Test
    void recoverFromAvailableThrows() {
        LiberatedSlot slot = createSlot();
        assertThrows(IllegalStateException.class, () -> slot.recover(fixedClock()));
    }

    @Test
    void recoverTwiceThrows() {
        LiberatedSlot slot = createSlot();
        slot.offer(fixedClock());
        slot.recover(fixedClock());
        assertThrows(IllegalStateException.class, () -> slot.recover(fixedClock()));
    }

    @Test
    void returnToAvailableFromOffered() {
        LiberatedSlot slot = createSlot();
        slot.offer(fixedClock());
        slot.returnToAvailable(fixedClock());
        assertTrue(slot.isAvailable());
        assertEquals(SlotState.AVAILABLE, slot.state());
    }

    @Test
    void returnToAvailableFromAvailableThrows() {
        LiberatedSlot slot = createSlot();
        assertThrows(IllegalStateException.class, () -> slot.returnToAvailable(fixedClock()));
    }

    @Test
    void returnToAvailableFromRecoveredThrows() {
        LiberatedSlot slot = createSlot();
        slot.offer(fixedClock());
        slot.recover(fixedClock());
        assertThrows(IllegalStateException.class, () -> slot.returnToAvailable(fixedClock()));
    }

    @Test
    void createdSlotCannotBeOfferedOrRecovered() {
        LiberatedSlot slot = createSlot();
        assertThrows(IllegalStateException.class, () -> slot.recover(fixedClock()));
    }

    @Test
    void twoWindowsAvailable() {
        LiberatedSlot slot = LiberatedSlot.create("slot-2", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), twoWindows(), fixedClock());
        assertEquals(2, slot.windows().size());
        assertTrue(slot.isAvailable());
    }

    @Test
    void fiveWindowsValid() {
        LiberatedSlot slot = LiberatedSlot.create("slot-3", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), fiveWindows(), fixedClock());
        assertEquals(5, slot.windows().size());
        assertTrue(slot.isAvailable());
    }
}
