package com.fiap.vagacerta.application.port.out;

@FunctionalInterface
public interface AtomicOperation {

    <T> T execute(java.util.function.Supplier<T> work);
}
