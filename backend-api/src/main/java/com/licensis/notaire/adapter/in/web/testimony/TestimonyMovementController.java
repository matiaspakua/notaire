package com.licensis.notaire.adapter.in.web.testimony;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.licensis.notaire.domain.testimony.TestimonyMovementView;
import com.licensis.notaire.dto.DtoTestimony;
import com.licensis.notaire.application.port.in.testimony.ManageTestimonyMovementsUseCase;
import com.licensis.notaire.application.port.in.testimony.QueryTestimonyMovementsUseCase;
import com.licensis.notaire.application.port.out.testimony.TestimonyMovementOpsPort.DeleteResult;
import com.licensis.notaire.application.port.out.testimony.TestimonyMovementOpsPort.SaveResult;
import com.licensis.notaire.application.usecase.testimony.TestimonyReentry;
import com.licensis.notaire.domain.testimony.TestimonyConflictException;
import com.licensis.notaire.domain.testimony.TestimonyNotFoundException;
import com.licensis.notaire.domain.testimony.TestimonyOperationFailedException;
import com.licensis.notaire.domain.testimony.TestimonyStaleVersionException;
import com.licensis.notaire.domain.testimony.TestimonyUnexpectedResultException;
import com.licensis.notaire.dto.DtoTestimonyMovement;

import org.springdoc.core.annotations.ParameterObject;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.LocalDate;

/**
 * Testimony movements. Calls inbound ports only; orchestration and persistence live in the use cases
 * (issue #1787). Write failures throw domain exceptions mapped by
 * {@link TestimonyMovementExceptionHandler} (#577).
 */
@RestController
@RequestMapping("/api/v1/testimony-movements")
@Tag(name = "TestimonyMovement", description = "API for managing testimony movement")
public class TestimonyMovementController {

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public static DtoTestimonyMovement toDto(TestimonyMovementView view) {
        return JSON.convertValue(view, DtoTestimonyMovement.class);
    }

    public static TestimonyMovementView toView(DtoTestimonyMovement dto) {
        return JSON.convertValue(dto, TestimonyMovementView.class);
    }


    /** Create/update body; testimony and entry date are required on create (#655). */
    public static class TestimonyMovementWriteRequest extends DtoTestimonyMovement {
        @Override
        @NotNull
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        public DtoTestimony getTestimony() {
            return super.getTestimony();
        }

        @Override
        @NotNull
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        public LocalDate getDateEntry() {
            return super.getDateEntry();
        }
    }

    private final QueryTestimonyMovementsUseCase queryMovements;
    private final ManageTestimonyMovementsUseCase manageMovements;

    public TestimonyMovementController(
            QueryTestimonyMovementsUseCase queryMovements, ManageTestimonyMovementsUseCase manageMovements) {
        this.queryMovements = queryMovements;
        this.manageMovements = manageMovements;
    }

    @GetMapping
    @Operation(summary = "Get testimony movements, one page at a time",
            description = "Parameters: page (default 0), size (default 20), sort (for example idTestimonyMovement,desc)")
    public ResponseEntity<Page<DtoTestimonyMovement>> getAll(
            @ParameterObject @PageableDefault(size = 20, sort = "idTestimonyMovement", direction = Sort.Direction.DESC)
            Pageable pageable) {
        var order = pageable.getSort().stream().findFirst().orElse(null);
        String sort = order == null
                ? "idTestimonyMovement,desc"
                : order.getProperty() + "," + order.getDirection().name().toLowerCase();
        var result = queryMovements.findPage(pageable.getPageNumber(), pageable.getPageSize(), sort);
        var content = result.content().stream().map(TestimonyMovementController::toDto).toList();
        return ResponseEntity.ok(new PageImpl<>(content, pageable, result.totalElements()));
    }

    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Not found")
    })
    @GetMapping("/{id}")
    @Operation(summary = "Get testimony movement by ID")
    public ResponseEntity<DtoTestimonyMovement> getById(@PathVariable Integer id) {
        return queryMovements.findById(id)
                .map(TestimonyMovementController::toDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "409", description = "Conflict")
    })
    @PostMapping
    @Operation(summary = "Create testimony movement")
    public ResponseEntity<DtoTestimonyMovement> create(@Valid @RequestBody TestimonyMovementWriteRequest dto) {
        return switch (manageMovements.create(toView(dto))) {
            case SaveResult.Created created -> ResponseEntity.status(HttpStatus.CREATED).body(toDto(created.dto()));
            case SaveResult.Failed failed ->
                throw new TestimonyOperationFailedException(
                        TestimonyOperationFailedException.Operation.CREATE, failed.cause());
            case SaveResult.Updated ignored ->
                throw new TestimonyUnexpectedResultException("unexpected Updated on create");
            case SaveResult.NotFound ignored -> throw new TestimonyNotFoundException();
            case SaveResult.StaleVersion ignored -> throw new TestimonyStaleVersionException();
        };
    }

    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "404", description = "Not found"),
            @ApiResponse(responseCode = "409",
                    description = "version is not the stored one: another user modified the record")
    })
    @PutMapping("/{id}")
    @Operation(summary = "Update testimony movement")
    public ResponseEntity<Void> update(
            @PathVariable Integer id, @Valid @RequestBody TestimonyMovementWriteRequest dto) {
        return switch (manageMovements.update(id, toView(dto))) {
            case SaveResult.Updated ignored -> ResponseEntity.ok().build();
            case SaveResult.NotFound ignored -> throw new TestimonyNotFoundException();
            case SaveResult.StaleVersion ignored -> throw new TestimonyStaleVersionException();
            case SaveResult.Failed failed ->
                throw new TestimonyOperationFailedException(
                        TestimonyOperationFailedException.Operation.UPDATE, failed.cause());
            case SaveResult.Created ignored ->
                throw new TestimonyUnexpectedResultException("unexpected Created on update");
        };
    }

    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "404", description = "Not found")
    })
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete testimony movement")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        return switch (manageMovements.delete(id)) {
            case DeleteResult.Deleted ignored -> ResponseEntity.noContent().build();
            case DeleteResult.NotFound ignored -> throw new TestimonyNotFoundException();
            case DeleteResult.Conflict conflict -> throw new TestimonyConflictException(conflict.message());
        };
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "The testimony is not verified or already has an open movement"),
            @ApiResponse(responseCode = "404", description = "Testimony not found")
    })
    @PostMapping("/{idTestimony}/enter-registration")
    @Operation(summary = "Enter testimony for registration",
            description = "Records the entry date of a verified testimony at the property registry")
    public ResponseEntity<DtoTestimonyMovement> registerEntry(@PathVariable Integer idTestimony) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(manageMovements.registerEntry(idTestimony)));
    }

    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "The prior registration entry is missing"),
            @ApiResponse(responseCode = "404", description = "Testimony not found")
    })
    @PostMapping("/{idTestimony}/register-inscription")
    @Operation(summary = "Record registration of the testimony",
            description = "Marks the open testimony movement as registered and records the date")
    public ResponseEntity<DtoTestimonyMovement> registerInscription(@PathVariable Integer idTestimony) {
        return ResponseEntity.ok(toDto(manageMovements.registerInscription(idTestimony)));
    }

    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "The testimony is not registered"),
            @ApiResponse(responseCode = "404", description = "Testimony not found")
    })
    @PostMapping("/{idTestimony}/withdraw")
    @Operation(summary = "Withdraw a registered testimony",
            description = "Records the exit date and carton number of a registered testimony")
    public ResponseEntity<DtoTestimonyMovement> withdraw(
            @PathVariable Integer idTestimony, @Valid @RequestBody DtoTestimonyMovement dto) {
        return ResponseEntity.ok(toDto(manageMovements.withdraw(idTestimony, dto.getCardNumber())));
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400",
                    description = "The testimony was not withdrawn earlier, or the observed re-entry has no notes"),
            @ApiResponse(responseCode = "404", description = "Testimony not found")
    })
    @PostMapping("/{idTestimony}/reenter")
    @Operation(summary = "Re-enter a withdrawn testimony",
            description = "Creates a new entry movement for a previously withdrawn testimony, without "
                    + "changing the previous movement. The body is optional: carton number, whether it was observed "
                    + "by the registry, and notes (required when it was observed)")
    public ResponseEntity<DtoTestimonyMovement> reenter(
            @PathVariable Integer idTestimony, @RequestBody(required = false) DtoTestimonyMovement dto) {
        TestimonyReentry reentry = dto == null
                ? TestimonyReentry.empty()
                : new TestimonyReentry(dto.getCardNumber(), dto.isObservedByRegistry(), dto.getNotes());
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(manageMovements.reenter(idTestimony, reentry)));
    }
}
