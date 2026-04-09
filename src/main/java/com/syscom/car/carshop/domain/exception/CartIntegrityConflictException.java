package com.syscom.car.carshop.domain.exception;

public class CartIntegrityConflictException extends RuntimeException {

    public CartIntegrityConflictException(String message) {
        super(message);
    }

    public CartIntegrityConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
