package com.syscom.car.carshop.adapter.in.web;

import com.syscom.car.carshop.domain.exception.AuthIntegrationException;
import com.syscom.car.carshop.domain.exception.CartItemNotFoundException;
import com.syscom.car.carshop.domain.exception.CartIntegrityConflictException;
import com.syscom.car.carshop.domain.exception.CatalogIntegrationException;
import com.syscom.car.carshop.domain.exception.ConcurrentCartModificationException;
import com.syscom.car.carshop.domain.exception.CouponCapabilityDeniedException;
import com.syscom.car.carshop.domain.exception.CouponNotApplicableException;
import com.syscom.car.carshop.domain.exception.CouponNotFoundException;
import com.syscom.car.carshop.domain.exception.InvalidQuantityException;
import com.syscom.car.carshop.domain.exception.ProductNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleResponseStatusException(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(errorBody(resolveMessage(ex.getReason(), ex.getMessage(), "Request failed")));
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<Map<String, String>> handleAuthenticationException(
            org.springframework.security.core.AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(errorBody(resolveMessage(ex.getMessage(), "No autorizado")));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDeniedException(
            org.springframework.security.access.AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody(resolveMessage(ex.getMessage(), "Acceso denegado")));
    }

    @ExceptionHandler({ NoHandlerFoundException.class, NoResourceFoundException.class })
    public ResponseEntity<Map<String, String>> handleNotFound(Exception ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody(resolveMessage(ex.getMessage(), "Not Found")));
    }

    @ExceptionHandler(ErrorResponseException.class)
    public ResponseEntity<Map<String, String>> handleErrorResponseException(ErrorResponseException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(errorBody(resolveMessage(ex.getBody().getDetail(), ex.getMessage(), "Request failed")));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }

    @ExceptionHandler({
            HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class,
            IllegalArgumentException.class,
            InvalidQuantityException.class,
            CouponNotApplicableException.class
    })
    public ResponseEntity<Map<String, String>> handleBadRequest(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(errorBody(resolveMessage(ex.getMessage(), "Solicitud invalida")));
    }

    @ExceptionHandler({
            ProductNotFoundException.class,
            CartItemNotFoundException.class,
            CouponNotFoundException.class
    })
    public ResponseEntity<Map<String, String>> handleNotFoundDomain(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody(resolveMessage(ex.getMessage(), "Not Found")));
    }

    @ExceptionHandler(CouponCapabilityDeniedException.class)
    public ResponseEntity<Map<String, String>> handleForbidden(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody(resolveMessage(ex.getMessage(), "Acceso denegado")));
    }

    @ExceptionHandler(ConcurrentCartModificationException.class)
    public ResponseEntity<Map<String, String>> handleConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody(resolveMessage(ex.getMessage(), "Conflicto al actualizar el carrito")));
    }

    @ExceptionHandler(CartIntegrityConflictException.class)
    public ResponseEntity<Map<String, String>> handleIntegrityConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody(resolveMessage(ex.getMessage(), "Conflicto de integridad al guardar el carrito")));
    }

    @ExceptionHandler({
            CatalogIntegrationException.class,
            AuthIntegrationException.class
    })
    public ResponseEntity<Map<String, String>> handleBadGateway(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(errorBody(resolveMessage(ex.getMessage(), "Bad Gateway")));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpectedException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorBody(resolveMessage(ex.getMessage(), "Internal Server Error")));
    }

    private Map<String, String> errorBody(String message) {
        Map<String, String> body = new HashMap<>();
        body.put("message", message);
        return body;
    }

    private String resolveMessage(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate;
            }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase();
    }
}
