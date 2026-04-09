package com.syscom.car.carshop.domain.exception;

public class ConcurrentCartModificationException extends RuntimeException {

    public ConcurrentCartModificationException(String message) {
        super(message);
    }
}
