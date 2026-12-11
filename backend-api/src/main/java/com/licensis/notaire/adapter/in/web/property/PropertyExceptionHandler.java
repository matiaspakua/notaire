package com.licensis.notaire.adapter.in.web.property;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

import org.springframework.http.HttpStatus;

import com.licensis.notaire.domain.property.PropertyNotFoundException;
import com.licensis.notaire.domain.property.PropertyReferencedException;

/** Maps the domain not-found exception, which carries no HTTP status, to the empty 404 clients already get. */
@RestControllerAdvice(assignableTypes = PropertyController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class PropertyExceptionHandler {

    @ExceptionHandler(PropertyNotFoundException.class)
    ResponseEntity<Void> notFound() {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(PropertyReferencedException.class)
    ResponseEntity<Map<String, String>> referenced(PropertyReferencedException referenced) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", referenced.getMessage()));
    }
}
