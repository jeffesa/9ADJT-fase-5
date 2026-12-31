package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.MetricsGateway;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import com.fiap.vagacerta.domain.slot.SlotState;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class FakeMetricsGateway implements MetricsGateway {

    private static final int MAX_LIMIT = 100;
    private final FakeSlotGateway slotGateway;

    public FakeMetricsGateway(FakeSlotGateway slotGateway) {
        this.slotGateway = slotGateway;
    }

    @Override
    public MetricsOutput query(Instant from, Instant to, String cursor, int limit) {
        List<LiberatedSlot> evidence = slotGateway.all().values().stream()
                .filter(slot -> !slot.createdAt().isBefore(from) && slot.createdAt().isBefore(to))
                .sorted(Comparator.comparing(LiberatedSlot::createdAt)
                        .thenComparing(LiberatedSlot::slotId))
                .toList();

        long liberated = evidence.size();
        long recovered = evidence.stream()
                .filter(LiberatedSlot::isRecovered)
                .filter(slot -> !slot.updatedAt().isBefore(from) && slot.updatedAt().isBefore(to))
                .count();
        Double rate = liberated == 0 ? null : (double) recovered / (double) liberated;

        int startIndex = cursor == null || cursor.isBlank() ? 0 : Integer.parseInt(cursor) + 1;
        int effectiveLimit = Math.min(Math.max(limit, 1), MAX_LIMIT);
        int endIndex = Math.min(startIndex + effectiveLimit, evidence.size());
        boolean hasMore = endIndex < evidence.size();
        String nextCursor = hasMore ? String.valueOf(endIndex - 1) : null;

        return new MetricsOutput(liberated, recovered, rate, nextCursor, hasMore);
    }
}