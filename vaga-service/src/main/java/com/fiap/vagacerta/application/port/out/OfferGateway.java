package com.fiap.vagacerta.application.port.out;

import com.fiap.vagacerta.domain.offer.SlotOffer;
import java.util.List;
import java.util.Optional;

public interface OfferGateway {

    Optional<SlotOffer> findById(String offerId);

    List<SlotOffer> findBySlot(String slotId);

    Optional<SlotOffer> findPendingBySlot(String slotId);

    void save(SlotOffer offer);

    List<SlotOffer> findExpiredByNow(java.time.Instant now, int limit);
}
