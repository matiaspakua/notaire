package com.licensis.notaire.adapter.in.web.management;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.licensis.notaire.application.port.in.management.QueryManagementsUseCase;
import com.licensis.notaire.domain.management.ManagementCaseSummaryView;
import com.licensis.notaire.dto.DtoManagementCaseSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/managements")
@Tag(name = "Managements", description = "API for deed managements")
public class ManagementCaseSummaryController {

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public static DtoManagementCaseSummary toDto(ManagementCaseSummaryView view) {
        return JSON.convertValue(view, DtoManagementCaseSummary.class);
    }

    private final QueryManagementsUseCase queryManagements;

    public ManagementCaseSummaryController(QueryManagementsUseCase queryManagements) {
        this.queryManagements = queryManagements;
    }

    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "404", description = "Management not found")
    })
    @GetMapping("/{id}/case-summary")
    @Operation(summary = "CU07/CU11/CU12/CU70 - Get the deeds, testimonies and copies of a management")
    public ResponseEntity<DtoManagementCaseSummary> getCaseSummary(@PathVariable Integer id) {
        return ResponseEntity.ok(toDto(queryManagements.getCaseSummary(id)));
    }
}
