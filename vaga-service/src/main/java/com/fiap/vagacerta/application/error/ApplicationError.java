package com.fiap.vagacerta.application.error;

public interface ApplicationError {

    ErrorType type();

    String detail();
}
