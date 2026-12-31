package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.in.AcceptOfferInPort;
import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.CreateSlotInPort;
import com.fiap.vagacerta.application.port.in.DeclareInterestInPort;
import com.fiap.vagacerta.application.port.in.DeclineOfferInPort;
import com.fiap.vagacerta.application.port.in.ExpireOfferInPort;
import com.fiap.vagacerta.application.port.in.ExpireOffersBatchInPort;
import com.fiap.vagacerta.application.port.in.OfferNextInPort;
import com.fiap.vagacerta.application.port.in.QueryMetricsInPort;
import com.fiap.vagacerta.application.port.in.ReofferInPort;
import com.fiap.vagacerta.application.port.in.WithdrawInterestInPort;
import com.fiap.vagacerta.application.service.MatchingService;
import com.fiap.vagacerta.application.service.OfferExpirationService;
import com.fiap.vagacerta.application.usecase.AcceptOfferUseCase;
import com.fiap.vagacerta.application.usecase.CreateSlotUseCase;
import com.fiap.vagacerta.application.usecase.DeclareInterestUseCase;
import com.fiap.vagacerta.application.usecase.DeclineOfferUseCase;
import com.fiap.vagacerta.application.usecase.ExpireOfferUseCase;
import com.fiap.vagacerta.application.usecase.ExpireOffersBatchUseCase;
import com.fiap.vagacerta.application.usecase.OfferNextUseCase;
import com.fiap.vagacerta.application.usecase.QueryMetricsUseCase;
import com.fiap.vagacerta.application.usecase.ReofferUseCase;
import com.fiap.vagacerta.application.usecase.WithdrawInterestUseCase;
import java.time.Clock;

/**
 * Composition root that wires the fake gateways into every use case so the
 * full MVP flow runs locally without AWS, DynamoDB, LocalStack or HTTP.
 */
public final class FakeLocalServiceComposition {

    private final FakePersistence persistence;
    private final Clock clock;
    private final AuthenticationPort authentication;

    public FakeLocalServiceComposition(FakePersistence persistence, Clock clock, AuthenticationPort authentication) {
        this.persistence = persistence;
        this.clock = clock;
        this.authentication = authentication;
    }

    public CreateSlotInPort createSlot() {
        return new CreateSlotUseCase(clock, persistence.slotGateway(), authentication);
    }

    public DeclareInterestInPort declareInterest() {
        return new DeclareInterestUseCase(clock, persistence.interestGateway(), authentication);
    }

    public WithdrawInterestInPort withdrawInterest() {
        return new WithdrawInterestUseCase(persistence.interestGateway(), authentication);
    }

    public OfferNextInPort offerNext() {
        return new OfferNextUseCase(matchingService(), authentication);
    }

    public AcceptOfferInPort acceptOffer() {
        return new AcceptOfferUseCase(matchingService(), authentication);
    }

    public DeclineOfferInPort declineOffer() {
        return new DeclineOfferUseCase(matchingService(), authentication);
    }

    public ExpireOfferInPort expireOffer() {
        return new ExpireOfferUseCase(matchingService(), authentication);
    }

    public ReofferInPort reoffer() {
        return new ReofferUseCase(clock, matchingService(), authentication);
    }

    public QueryMetricsInPort queryMetrics() {
        return new QueryMetricsUseCase(persistence.metricsGateway(), authentication);
    }

    public ExpireOffersBatchInPort expireOffersBatch() {
        return new ExpireOffersBatchUseCase(new OfferExpirationService(clock, persistence.offerGateway(), matchingService()));
    }

    public MatchingService matchingService() {
        return new MatchingService(
                clock,
                persistence.slotGateway(),
                persistence.interestGateway(),
                persistence.offerGateway(),
                persistence.atomicOperation(),
                persistence.eventPublisher(),
                persistence.notificationSender());
    }
}