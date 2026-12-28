package com.licensis.notaire.adapter.in.web.folio;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.licensis.notaire.domain.folio.FolioInvalidException;
import com.licensis.notaire.domain.folio.FolioNotFoundException;

/**
 * Maps Folio domain exceptions to the HTTP shapes FolioController already returned (#577).
 * A numbering refusal is a {@code ProtocolNumberConflictException} and keeps the standard body.
 */
@RestControllerAdvice(assignableTypes = FolioController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class FolioExceptionHandler {

    @ExceptionHandler(FolioNotFoundException.class)
    ResponseEntity<Void> notFound() {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(FolioInvalidException.class)
    ResponseEntity<Void> invalid() {
        return ResponseEntity.badRequest().build();
    }
}
