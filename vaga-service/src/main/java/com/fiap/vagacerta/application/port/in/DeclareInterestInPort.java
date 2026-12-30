package com.fiap.vagacerta.application.port.in;

import com.fiap.vagacerta.domain.interest.WaitingInterest;
import com.fiap.vagacerta.domain.shared.Service;
import com.fiap.vagacerta.domain.shared.Unit;
import com.fiap.vagacerta.domain.shared.Window;
import java.util.List;

public interface DeclareInterestInPort {

    DeclareInterestOutput execute(DeclareInterestCommand command);

    record DeclareInterestCommand(
            String interestId,
            Unit unit,
            Service service,
            List<Window> windows
    ) {}

    record DeclareInterestOutput(
            String interestId,
            String unitId,
            String serviceId,
            String state
    ) {}
}
