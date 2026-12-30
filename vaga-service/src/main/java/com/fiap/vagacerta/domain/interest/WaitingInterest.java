package com.fiap.vagacerta.domain.interest;

import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class WaitingInterest {

    private final String interestId;
    private final String patientId;
    private final Unit unit;
    private final Service service;
    private final List<Window> windows;
    private InterestState state;
    private Instant createdAt;
    private Instant updatedAt;

    private WaitingInterest(String interestId, String patientId, Unit unit, Service service, List<Window> windows, InterestState state, Instant createdAt, Instant updatedAt) {
        this.interestId = Objects.requireNonNull(interestId, "interestId cannot be null");
        this.patientId = patientId;
        this.unit = Objects.requireNonNull(unit, "unit cannot be null");
        this.service = Objects.requireNonNull(service, "service cannot be null");
        this.windows = List.copyOf(Objects.requireNonNull(windows, "windows cannot be null"));
        if (this.windows.size() < 1 || this.windows.size() > 5) {
            throw new IllegalArgumentException("A waiting interest must have between 1 and 5 windows: got " + this.windows.size());
        }
        this.state = Objects.requireNonNull(state, "state cannot be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt cannot be null");
    }

    public static WaitingInterest create(String interestId, Unit unit, Service service, List<Window> windows, Clock clock) {
        return create(interestId, null, unit, service, windows, clock);
    }

    public static WaitingInterest create(String interestId, String patientId, Unit unit, Service service, List<Window> windows, Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        validateWindows(windows);
        Instant now = clock.instant();
        return new WaitingInterest(interestId, patientId, unit, service, windows, InterestState.WAITING, now, now);
    }

    public static void validateWindows(List<Window> windows) {
        Objects.requireNonNull(windows, "windows cannot be null");
        if (windows.isEmpty()) {
            throw new IllegalArgumentException("A waiting interest must have at least one window");
        }
        if (windows.size() > 5) {
            throw new IllegalArgumentException("A waiting interest cannot have more than 5 windows");
        }
    }

    public void offer(Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        if (state != InterestState.WAITING) {
            throw new IllegalStateException("Cannot offer interest in state " + state);
        }
        this.state = InterestState.OFFERED;
        this.updatedAt = clock.instant();
    }

    public void fulfill(Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        if (state != InterestState.OFFERED) {
            throw new IllegalStateException("Cannot fulfill interest in state " + state);
        }
        this.state = InterestState.FULFILLED;
        this.updatedAt = clock.instant();
    }

    public void returnToWaiting(Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        if (state != InterestState.OFFERED) {
            throw new IllegalStateException("Cannot return interest to waiting in state " + state);
        }
        this.state = InterestState.WAITING;
        this.updatedAt = clock.instant();
    }

    public boolean isWaiting() {
        return state == InterestState.WAITING;
    }

    public boolean isOffered() {
        return state == InterestState.OFFERED;
    }

    public boolean isFulfilled() {
        return state == InterestState.FULFILLED;
    }

    public String interestId() {
        return interestId;
    }

    public String patientId() {
        return patientId;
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

    public InterestState state() {
        return state;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant enteredAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WaitingInterest that = (WaitingInterest) o;
        return interestId.equals(that.interestId);
    }

    @Override
    public int hashCode() {
        return interestId.hashCode();
    }

    @Override
    public String toString() {
        return "WaitingInterest{" +
                "interestId='" + interestId + '\'' +
                ", unit=" + unit +
                ", service=" + service +
                ", windows=" + windows +
                ", state=" + state +
                '}';
    }
}
