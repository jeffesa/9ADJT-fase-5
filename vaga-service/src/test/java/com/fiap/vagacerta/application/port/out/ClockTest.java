package com.fiap.vagacerta.application.port.out;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class ClockTest {

    @Test
    void systemUtcClockShouldReturnInstantNotBeforeEpoch() {
        Clock clock = Clock.systemUTC();
        assertNotNull(clock);
        Instant instant = clock.instant();
        assertNotNull(instant);
        assertTrue(!instant.isBefore(Instant.EPOCH));
    }
}
