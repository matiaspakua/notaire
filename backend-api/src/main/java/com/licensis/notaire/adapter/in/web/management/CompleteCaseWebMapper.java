package com.licensis.notaire.adapter.in.web.management;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.licensis.notaire.application.port.out.management.ManagementOpsPort.CompleteCaseResult;
import com.licensis.notaire.domain.management.ManagementSummaryView;
import com.licensis.notaire.dto.DtoManagementSummary;

/**
 * Maps complete-case write results to HTTP responses (#577).
 */
public class CompleteCaseWebMapper {

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public static DtoManagementSummary toDto(ManagementSummaryView view) {
        return JSON.convertValue(view, DtoManagementSummary.class);
    }

    public ResponseEntity<DtoManagementSummary> mapCreateResult(CompleteCaseResult result) {
        return switch (result) {
            case CompleteCaseResult.Created created -> ResponseEntity.status(HttpStatus.CREATED)
                    .body(toDto(created.summary()));
            case CompleteCaseResult.BadRequest ignored -> ResponseEntity.badRequest().build();
            case CompleteCaseResult.NotFound ignored -> ResponseEntity.notFound().build();
            case CompleteCaseResult.Updated ignored -> ResponseEntity.ok().build();
        };
    }

    public ResponseEntity<DtoManagementSummary> mapUpdateResult(CompleteCaseResult result) {
        return switch (result) {
            case CompleteCaseResult.Updated updated -> ResponseEntity.ok(toDto(updated.summary()));
            case CompleteCaseResult.BadRequest ignored -> ResponseEntity.badRequest().build();
            case CompleteCaseResult.NotFound ignored -> ResponseEntity.notFound().build();
            case CompleteCaseResult.Created ignored -> ResponseEntity.status(HttpStatus.CREATED).build();
        };
    }
}
