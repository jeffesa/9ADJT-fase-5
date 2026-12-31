package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.domain.interest.WaitingInterest;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class FakeInterestGatewayTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void saveAndFindById() {
        FakeInterestGateway gateway = new FakeInterestGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        WaitingInterest interest = WaitingInterest.create("interest-1", unit, service, windows, clock);
        gateway.save(interest);

        assertTrue(gateway.findById("interest-1").isPresent());
        assertEquals("interest-1", gateway.findById("interest-1").get().interestId());
        assertEquals("WAITING", gateway.findById("interest-1").get().state().name());
    }

    @Test
    void deleteRemovesInterest() {
        FakeInterestGateway gateway = new FakeInterestGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        WaitingInterest interest = WaitingInterest.create("interest-2", unit, service, windows, clock);
        gateway.save(interest);
        assertTrue(gateway.findById("interest-2").isPresent());

        gateway.delete("interest-2");
        assertFalse(gateway.findById("interest-2").isPresent());
    }

    @Test
    void findCandidatesFiltersByUnitAndService() {
        FakeInterestGateway gateway = new FakeInterestGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Service otherService = new Service("OTHER", "Other");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        WaitingInterest i1 = WaitingInterest.create("interest-1", unit, service, windows, clock);
        WaitingInterest i2 = WaitingInterest.create("interest-2", unit, otherService, windows, clock);
        WaitingInterest i3 = WaitingInterest.create("interest-3", unit, service, windows, clock);

        gateway.save(i1);
        gateway.save(i2);
        gateway.save(i3);

        List<WaitingInterest> candidates = gateway.findCandidates("unit-1", "CONSULTATION", windows, 100);
        assertEquals(2, candidates.size());
        assertTrue(candidates.stream().anyMatch(i -> i.interestId().equals("interest-1")));
        assertTrue(candidates.stream().anyMatch(i -> i.interestId().equals("interest-3")));
    }

    @Test
    void findCandidatesLimitsToLimitAndSortsByEnteredAtThenInterestId() {
        FakeInterestGateway gateway = new FakeInterestGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        // Create interests in specific order
        WaitingInterest earliest = WaitingInterest.create("interest-z", unit, service, List.of(new Window(NOW.plusSeconds(7200), NOW.plusSeconds(10800))), clock);
        WaitingInterest latest = WaitingInterest.create("interest-a", unit, service, windows, clock);

        gateway.save(latest);
        gateway.save(earliest);

        List<WaitingInterest> candidates = gateway.findCandidates("unit-1", "CONSULTATION", windows, 1);
        assertEquals(1, candidates.size());
        assertEquals("interest-a", candidates.get(0).interestId());

        // With limit 2, should return both sorted
        List<WaitingInterest> candidates2 = gateway.findCandidates("unit-1", "CONSULTATION", windows, 2);
        assertEquals(2, candidates2.size());
        assertEquals("interest-a", candidates2.get(0).interestId());
        assertEquals("interest-z", candidates2.get(1).interestId());
    }

    @Test
    void findCandidatesRespectsMaxLimitOf100() {
        FakeInterestGateway gateway = new FakeInterestGateway();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Service service = new Service("CONSULTATION", "Consultation");
        Unit unit = new Unit("unit-1", "Unit 1");
        List<Window> windows = List.of(new Window(NOW.plusSeconds(3600), NOW.plusSeconds(7200)));

        // Create 150 interests
        for (int i = 0; i < 150; i++) {
            String id = "interest-" + i;
            WaitingInterest interest = WaitingInterest.create(id, unit, service, windows, clock);
            gateway.save(interest);
        }

        List<WaitingInterest> candidates = gateway.findCandidates("unit-1", "CONSULTATION", windows, 100);
        assertEquals(100, candidates.size());

        List<WaitingInterest> candidatesMore = gateway.findCandidates("unit-1", "CONSULTATION", windows, 200);
        assertEquals(100, candidatesMore.size()); // Max 100 enforced
    }
}