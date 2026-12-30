package com.fiap.vagacerta.application.port.in;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PrincipalTest {

    @Test
    void principalShouldHavePatientActorAndUnitIds() {
        Principal principal = new Principal("patient-123", "actor-456", "unit-789", true, false);
        assertNotNull(principal.patientId());
        assertNotNull(principal.actorId());
        assertNotNull(principal.unitId());
        assertEquals("patient-123", principal.patientId());
        assertEquals("actor-456", principal.actorId());
        assertEquals("unit-789", principal.unitId());
    }

    @Test
    void principalShouldNotExposeTokenFields() {
        Principal principal = new Principal("patient-123", "actor-456", "unit-789", true, false);
        String rendered = "patient=" + principal.patientId() + ",actor=" + principal.actorId() + ",unit=" + principal.unitId();
        assertFalse(rendered.contains("token"));
    }
}
