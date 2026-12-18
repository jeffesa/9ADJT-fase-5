package com.fiap.vagacerta.domain.slot;

import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class LiberatedSlot {

    private final String slotId;
    private final Unit unit;
    private final Service service;
    private final List<Window> windows;
    private SlotState state;
    private Instant createdAt;
    private Instant updatedAt;

    private LiberatedSlot(String slotId, Unit unit, Service service, List<Window> windows, SlotState state, Instant createdAt, Instant updatedAt) {
        this.slotId = Objects.requireNonNull(slotId, "slotId cannot be null");
        this.unit = Objects.requireNonNull(unit, "unit cannot be null");
        this.service = Objects.requireNonNull(service, "service cannot be null");
        this.windows = List.copyOf(Objects.requireNonNull(windows, "windows cannot be null"));
        if (this.windows.size() < 1 || this.windows.size() > 5) {
            throw new IllegalArgumentException("A slot must have between 1 and 5 windows: got " + this.windows.size());
        }
        this.state = Objects.requireNonNull(state, "state cannot be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt cannot be null");
    }

    public static LiberatedSlot create(String slotId, Unit unit, Service service, List<Window> windows, Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        validateWindows(windows);
        Instant now = clock.instant();
        return new LiberatedSlot(slotId, unit, service, windows, SlotState.AVAILABLE, now, now);
    }

    public static void validateWindows(List<Window> windows) {
        Objects.requireNonNull(windows, "windows cannot be null");
        if (windows.isEmpty()) {
            throw new IllegalArgumentException("A slot must have at least one window");
        }
        if (windows.size() > 5) {
            throw new IllegalArgumentException("A slot cannot have more than 5 windows");
        }
    }

    public void offer(Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        if (state != SlotState.AVAILABLE) {
            throw new IllegalStateException("Cannot offer slot in state " + state);
        }
        this.state = SlotState.OFFERED;
        this.updatedAt = clock.instant();
    }

    public void recover(Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        if (state != SlotState.OFFERED) {
            throw new IllegalStateException("Cannot recover slot in state " + state);
        }
        this.state = SlotState.RECOVERED;
        this.updatedAt = clock.instant();
    }

    public void returnToAvailable(Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        if (state != SlotState.OFFERED) {
            throw new IllegalStateException("Cannot return slot to available in state " + state);
        }
        this.state = SlotState.AVAILABLE;
        this.updatedAt = clock.instant();
    }

    public boolean isAvailable() {
        return state == SlotState.AVAILABLE;
    }

    public boolean isOffered() {
        return state == SlotState.OFFERED;
    }

    public boolean isRecovered() {
        return state == SlotState.RECOVERED;
    }

    public String slotId() {
        return slotId;
    }

    public Unit unit() {
        return unit;
    }

    public Service service() {
        return service;
    }

    public List<Window> windows() {
        return windows;
    }

    public SlotState state() {
        return state;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LiberatedSlot that = (LiberatedSlot) o;
        return slotId.equals(that.slotId);
    }

    @Override
    public int hashCode() {
        return slotId.hashCode();
    }

    @Override
    public String toString() {
        return "LiberatedSlot{" +
                "slotId='" + slotId + '\'' +
                ", unit=" + unit +
                ", service=" + service +
                ", windows=" + windows +
                ", state=" + state +
                '}';
    }
}
