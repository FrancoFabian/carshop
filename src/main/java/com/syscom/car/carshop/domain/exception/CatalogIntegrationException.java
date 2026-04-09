package com.syscom.car.carshop.domain.exception;

public class CatalogIntegrationException extends RuntimeException {

    public CatalogIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }

    public CatalogIntegrationException(String message) {
        super(message);
    }
}
