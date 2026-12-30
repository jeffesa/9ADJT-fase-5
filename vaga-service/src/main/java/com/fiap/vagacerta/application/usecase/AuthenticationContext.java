package com.fiap.vagacerta.application.usecase;

import com.fiap.vagacerta.application.port.in.AuthenticationPort;
import com.fiap.vagacerta.application.port.in.Principal;

import java.util.Objects;

final class AuthenticationContext {
    static final AuthenticationPort ALLOW_ALL = () -> new Principal("legacy-patient", "legacy-actor", "*", true, true);

    private AuthenticationContext() {
    }

    static Principal resolve(AuthenticationPort authenticationPort) {
        return Objects.requireNonNull(authenticationPort.resolvePrincipal(), "resolved principal cannot be null");
    }

    static void requireOperator(Principal principal, String operation) {
        if (!principal.operator()) {
            throw new IllegalStateException("Authorization denied for " + operation);
        }
    }

    static void requirePatient(Principal principal, String operation) {
        if (!principal.actorIsPatient()) {
            throw new IllegalStateException("Authorization denied for " + operation);
        }
    }

    static void requirePatientOrOperator(Principal principal, String operation) {
        if (!principal.actorIsPatient() && !principal.operator()) {
            throw new IllegalStateException("Authorization denied for " + operation);
        }
    }

    static void requireUnit(Principal principal, String unitId, String operation) {
        if (!"*".equals(principal.unitId()) && !principal.unitId().equals(unitId)) {
            throw new IllegalStateException("Authorization denied for " + operation);
        }
    }
}
