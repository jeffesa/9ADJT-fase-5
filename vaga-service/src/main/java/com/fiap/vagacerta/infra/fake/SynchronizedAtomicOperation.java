package com.fiap.vagacerta.infra.fake;

import com.fiap.vagacerta.application.port.out.AtomicOperation;
import java.util.function.Supplier;

public final class SynchronizedAtomicOperation implements AtomicOperation {

    @Override
    public synchronized <T> T execute(Supplier<T> work) {
        return work.get();
    }
}