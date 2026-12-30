package com.fiap.vagacerta.application.port.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class AuthenticationPortTest {

    @Test
    void resolvedPrincipalShouldProvideIdentifiedIds() {
        AuthenticationPort port = () -> new Principal("patient-1", "actor-2", "unit-3", true, true);
        Principal principal = port.resolvePrincipal();
        assertNotNull(principal);
        assertEquals("patient-1", principal.patientId());
        assertEquals("actor-2", principal.actorId());
        assertEquals("unit-3", principal.unitId());
    }
}
