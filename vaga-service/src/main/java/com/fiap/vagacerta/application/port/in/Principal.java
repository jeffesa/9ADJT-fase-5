package com.fiap.vagacerta.application.port.in;

public final class Principal {

    private final String patientId;
    private final String actorId;
    private final String unitId;
    private final boolean actorIsPatient;
    private final boolean operator;

    public Principal(String patientId, String actorId, String unitId, boolean actorIsPatient, boolean operator) {
        this.patientId = java.util.Objects.requireNonNull(patientId, "patientId cannot be null");
        this.actorId = java.util.Objects.requireNonNull(actorId, "actorId cannot be null");
        this.unitId = java.util.Objects.requireNonNull(unitId, "unitId cannot be null");
        this.actorIsPatient = actorIsPatient;
        this.operator = operator;
    }

    public String patientId() {
        return patientId;
    }

    public String actorId() {
        return actorId;
    }

    public String unitId() {
        return unitId;
    }

    public boolean actorIsPatient() {
        return actorIsPatient;
    }

    public boolean operator() {
        return operator;
    }
}
