package com.fiap.vagacerta.application.port.out;

import com.fiap.vagacerta.domain.interest.WaitingInterest;
import java.util.List;
import java.util.Optional;

public interface InterestGateway {

    Optional<WaitingInterest> findById(String interestId);

    void save(WaitingInterest interest);

    void delete(String interestId);

    List<WaitingInterest> findCandidates(String unitId, String serviceCode, List<com.fiap.vagacerta.domain.shared.Window> windows, int limit);
}
