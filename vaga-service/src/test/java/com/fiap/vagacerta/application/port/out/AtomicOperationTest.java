package com.fiap.vagacerta.application.port.out;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

class AtomicOperationTest {

    @Test
    void executeShouldReturnSupplierResult() {
        AtomicOperation operation = new AtomicOperation() {
            @Override
            public <T> T execute(Supplier<T> work) {
                return work.get();
            }
        };
        assertEquals(42, operation.execute(() -> 42));
        assertEquals("result", operation.execute(() -> "result"));
    }
}
