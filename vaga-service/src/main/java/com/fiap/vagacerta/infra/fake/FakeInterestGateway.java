package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.InterestGateway;
import com.fiap.vagacerta.domain.interest.InterestState;
import com.fiap.vagacerta.domain.interest.WaitingInterest;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class FakeInterestGateway implements InterestGateway {

    private final Map<String, WaitingInterest> interests = new ConcurrentHashMap<>();

    @Override
    public Optional<WaitingInterest> findById(String interestId) {
        return Optional.ofNullable(interests.get(interestId));
    }

    @Override
    public void save(WaitingInterest interest) {
        interests.put(interest.interestId(), interest);
    }

    @Override
    public void delete(String interestId) {
        interests.remove(interestId);
    }

    public int count() {
        return interests.size();
    }

    public Map<String, WaitingInterest> all() {
        return Collections.unmodifiableMap(interests);
    }

    @Override
    public List<WaitingInterest> findCandidates(String unitId, String serviceCode,
                                                java.util.List<com.fiap.vagacerta.domain.shared.Window> windows,
                                                int limit) {
        return interests.values().stream()
                .filter(WaitingInterest::isWaiting)
                .filter(value -> value.unit().unitId().equals(unitId)
                        && value.service().serviceCode().equals(serviceCode))
                .sorted((a, b) -> {
                    int cmp = Long.compare(a.enteredAt().toEpochMilli(), b.enteredAt().toEpochMilli());
                    if (cmp != 0) return cmp;
                    return a.interestId().compareTo(b.interestId());
                })
                .limit(Math.min(limit, 100))
                .toList();
    }
}