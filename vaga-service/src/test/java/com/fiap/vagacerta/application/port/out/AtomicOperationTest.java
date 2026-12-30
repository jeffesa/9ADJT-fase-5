package com.fiap.vagacerta.application.port.out;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AtomicOperationTest {

    @Test
    void executeShouldReturnSupplierResult() {
        AtomicOperation operation = work -> work.get();
        assertEquals(42, operation.execute(() -> 42));
    }
}
