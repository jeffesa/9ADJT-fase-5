package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.SlotGateway;
import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class FakeSlotGateway implements SlotGateway {

    private final Map<String, LiberatedSlot> slots = new ConcurrentHashMap<>();

    @Override
    public Optional<LiberatedSlot> findById(String slotId) {
        return Optional.ofNullable(slots.get(slotId));
    }

    @Override
    public void save(LiberatedSlot slot) {
        slots.put(slot.slotId(), slot);
    }

    public int count() {
        return slots.size();
    }

    public Map<String, LiberatedSlot> all() {
        return Collections.unmodifiableMap(slots);
    }
}