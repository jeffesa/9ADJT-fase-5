package com.fiap.vagacerta.domain.interest;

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

class WaitingInterestDomainTest {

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

    private WaitingInterest createInterest() {
        Unit unit = new Unit("U001", "Unidade Teste");
        Service service = new Service("S001", "Serviço Teste");
        return WaitingInterest.create("interest-1", unit, service, oneWindow(), fixedClock());
    }

    @Test
    void createInterestWithNullIdThrows() {
        assertThrows(NullPointerException.class, () -> WaitingInterest.create(null, new Unit("U001", "Unidade"), new Service("S001", "Serviço"), oneWindow(), fixedClock()));
    }

    @Test
    void createInterestWithNullUnitThrows() {
        assertThrows(NullPointerException.class, () -> WaitingInterest.create("interest-1", null, new Service("S001", "Serviço"), oneWindow(), fixedClock()));
    }

    @Test
    void createInterestWithNullServiceThrows() {
        assertThrows(NullPointerException.class, () -> WaitingInterest.create("interest-1", new Unit("U001", "Unidade"), null, oneWindow(), fixedClock()));
    }

    @Test
    void createInterestWithNullWindowThrows() {
        assertThrows(NullPointerException.class, () -> WaitingInterest.create("interest-1", new Unit("U001", "Unidade"), new Service("S001", "Serviços"), null, fixedClock()));
    }

    @Test
    void createInterestWithNullClockThrows() {
        assertThrows(NullPointerException.class, () -> WaitingInterest.create("interest-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), oneWindow(), null));
    }

    @Test
    void createInterestCopiesWindowsAndExposesUnmodifiableView() {
        List<Window> source = new ArrayList<>(oneWindow());
        WaitingInterest interest = WaitingInterest.create("interest-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), source, fixedClock());
        Window originalWindow = source.get(0);
        source.set(0, new Window(Instant.parse("2026-01-01T16:00:00Z"), Instant.parse("2026-01-01T17:00:00Z")));

        assertEquals(List.of(originalWindow), interest.windows());
        assertThrows(UnsupportedOperationException.class, () -> interest.windows().clear());
        assertEquals(List.of(originalWindow), interest.windows());
    }

    @Test
    void createInterestWithNullWindowElementThrows() {
        assertThrows(NullPointerException.class, () -> WaitingInterest.create("interest-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), Arrays.asList((Window) null), fixedClock()));
    }
    @Test
    void createInterestWithMoreThan5WindowsThrows() {
        assertThrows(IllegalArgumentException.class, () -> WaitingInterest.create("interest-1", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), sixWindows(), fixedClock()));
    }

    @Test
    void createInterestWithZeroWindowsThrows() {
        assertThrows(IllegalArgumentException.class, () -> WaitingInterest.create("interest-1", new Unit("U001", "Unidade"), new Service("S001", "Serviços"), Collections.emptyList(), fixedClock()));
    }

    @Test
    void newInterestIsWaiting() {
        WaitingInterest interest = createInterest();
        assertTrue(interest.isWaiting());
        assertEquals(InterestState.WAITING, interest.state());
    }

    @Test
    void offerMovesToOffered() {
        WaitingInterest interest = createInterest();
        interest.offer(fixedClock());
        assertTrue(interest.isOffered());
        assertEquals(InterestState.OFFERED, interest.state());
    }

    @Test
    void offerTwiceThrows() {
        WaitingInterest interest = createInterest();
        interest.offer(fixedClock());
        assertThrows(IllegalStateException.class, () -> interest.offer(fixedClock()));
    }

    @Test
    void fulfillFromOfferedMovesToFulfilled() {
        WaitingInterest interest = createInterest();
        interest.offer(fixedClock());
        interest.fulfill(fixedClock());
        assertTrue(interest.isFulfilled());
        assertEquals(InterestState.FULFILLED, interest.state());
    }

    @Test
    void fulfillFromWaitingThrows() {
        WaitingInterest interest = createInterest();
        assertThrows(IllegalStateException.class, () -> interest.fulfill(fixedClock()));
    }

    @Test
    void fulfillTwiceThrows() {
        WaitingInterest interest = createInterest();
        interest.offer(fixedClock());
        interest.fulfill(fixedClock());
        assertThrows(IllegalStateException.class, () -> interest.fulfill(fixedClock()));
    }

    @Test
    void returnToWaitingFromOffered() {
        WaitingInterest interest = createInterest();
        interest.offer(fixedClock());
        interest.returnToWaiting(fixedClock());
        assertTrue(interest.isWaiting());
        assertEquals(InterestState.WAITING, interest.state());
    }

    @Test
    void returnToWaitingFromWaitingThrows() {
        WaitingInterest interest = createInterest();
        assertThrows(IllegalStateException.class, () -> interest.returnToWaiting(fixedClock()));
    }

    @Test
    void returnToWaitingFromFulfilledThrows() {
        WaitingInterest interest = createInterest();
        interest.offer(fixedClock());
        interest.fulfill(fixedClock());
        assertThrows(IllegalStateException.class, () -> interest.returnToWaiting(fixedClock()));
    }

    @Test
    void twoWindowsAvailable() {
        WaitingInterest interest = WaitingInterest.create("interest-2", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), twoWindows(), fixedClock());
        assertEquals(2, interest.windows().size());
        assertTrue(interest.isWaiting());
    }

    @Test
    void fiveWindowsValid() {
        WaitingInterest interest = WaitingInterest.create("interest-3", new Unit("U001", "Unidade"), new Service("S001", "Serviço"), fiveWindows(), fixedClock());
        assertEquals(5, interest.windows().size());
        assertTrue(interest.isWaiting());
    }
}
