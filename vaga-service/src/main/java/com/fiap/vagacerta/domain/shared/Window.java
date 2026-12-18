package com.fiap.vagacerta.domain.shared;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record Window(
        Instant start,
        Instant end
) {

    public Window {
        if (start == null || end == null) {
            throw new NullPointerException("Window start and end cannot be null");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Window end must be after start: start=" + start + ", end=" + end);
        }
    }

    public long durationMinutes() {
        return ChronoUnit.MINUTES.between(start, end);
    }

    public boolean contains(Instant instant) {
        return !instant.isBefore(start) && instant.isBefore(end);
    }
}
