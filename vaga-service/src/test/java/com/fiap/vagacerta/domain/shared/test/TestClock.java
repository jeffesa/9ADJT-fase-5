package com.fiap.vagacerta.domain.shared.test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

public final class TestClock extends Clock {

    private final Instant instant;

    private TestClock(Instant instant) {
        this.instant = instant;
    }

    public static TestClock at(Instant instant) {
        return new TestClock(instant);
    }

    @Override
    public Instant instant() {
        return instant;
    }

    @Override
    public ZoneId getZone() {
        return ZoneId.systemDefault();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }
}
