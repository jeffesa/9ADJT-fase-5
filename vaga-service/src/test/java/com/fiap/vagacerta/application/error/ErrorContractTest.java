package com.fiap.vagacerta.application.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class ErrorContractTest {

    @Test
    void validationErrorHasTypeAndDetail() {
        ApplicationError error = new ValidationError("slotId cannot be null");
        assertNotNull(error);
        assertEquals(ErrorType.VALIDATION, error.type());
        assertEquals("slotId cannot be null", error.detail());
    }

    @Test
    void notFoundErrorHasTypeAndDetail() {
        ApplicationError error = new NotFoundError("slot-9 not found");
        assertEquals(ErrorType.NOT_FOUND, error.type());
        assertEquals("slot-9 not found", error.detail());
    }

    @Test
    void authorizationErrorHasTypeAndDetail() {
        ApplicationError error = new AuthorizationError("actor is not authorized for unit");
        assertEquals(ErrorType.AUTHORIZATION, error.type());
        assertEquals("actor is not authorized for unit", error.detail());
    }

    @Test
    void stateConflictErrorHasTypeAndDetail() {
        ApplicationError error = new StateConflictError("slot is not in AVAILABLE state");
        assertEquals(ErrorType.STATE_CONFLICT, error.type());
        assertEquals("slot is not in AVAILABLE state", error.detail());
    }

    @Test
    void expiredOfferErrorHasTypeAndDetail() {
        ApplicationError error = new ExpiredOfferError("offer expired at 2026-01-01T12:00:00Z");
        assertEquals(ErrorType.EXPIRED_OFFER, error.type());
        assertEquals("offer expired at 2026-01-01T12:00:00Z", error.detail());
    }

    @Test
    void invalidOperationErrorHasTypeAndDetail() {
        ApplicationError error = new InvalidOperationError("cannot accept declined offer");
        assertEquals(ErrorType.INVALID_OPERATION, error.type());
        assertEquals("cannot accept declined offer", error.detail());
    }
}
