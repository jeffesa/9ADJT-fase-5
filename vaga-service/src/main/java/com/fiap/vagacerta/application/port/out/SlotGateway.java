package com.fiap.vagacerta.application.port.out;

import com.fiap.vagacerta.domain.slot.LiberatedSlot;
import java.util.Optional;

public interface SlotGateway {

    Optional<LiberatedSlot> findById(String slotId);

    void save(LiberatedSlot slot);
}
