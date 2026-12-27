package com.licensis.notaire.adapter.in.web.testimony;

import java.util.List;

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

import com.licensis.notaire.adapter.in.web.support.RequiredFields;
import com.licensis.notaire.application.port.in.testimony.ManageTestimoniesUseCase;
import com.licensis.notaire.application.port.in.testimony.QueryTestimoniesUseCase;
import com.licensis.notaire.application.port.out.testimony.TestimonyOpsPort.DeleteResult;
import com.licensis.notaire.application.port.out.testimony.TestimonyOpsPort.SaveResult;
import com.licensis.notaire.domain.testimony.TestimonyConflictException;
import com.licensis.notaire.domain.testimony.TestimonyNotFoundException;
import com.licensis.notaire.domain.testimony.TestimonyOperationFailedException;
import com.licensis.notaire.domain.testimony.TestimonyStaleVersionException;
import com.licensis.notaire.domain.testimony.TestimonyUnexpectedResultException;
import com.licensis.notaire.dto.DtoDeed;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.licensis.notaire.domain.testimony.TestimonyView;
import com.licensis.notaire.dto.DtoTestimony;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Testimonies. Calls inbound ports only; orchestration and persistence live in the use cases
 * (issue #1783). Write failures throw domain exceptions mapped by {@link TestimonyExceptionHandler}
 * (#577).
 */
@RestController
@RequestMapping("/api/v1/testimonies")
@Tag(name = "Testimony", description = "API for managing testimony")
public class TestimonyController {

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public static DtoTestimony toDto(TestimonyView view) {
        return JSON.convertValue(view, DtoTestimony.class);
    }

    public static TestimonyView toView(DtoTestimony dto) {
        return JSON.convertValue(dto, TestimonyView.class);
    }


    /**
     * Body of the full update: the same fields as {@link DtoTestimony}, with {@code number},
     * {@code flagged}, {@code verified} and {@code version} required. They map to NOT NULL columns and are
     * primitives in the DTO, so a missing one used to overwrite the stored value with 0/false
     * (issue #655, Owner decision Oct 9). Presence is recorded by the setters Jackson calls.
     * {@code notes} is replaced as sent; an absent {@code deed} keeps the stored link.
     * {@code version} is the one the client read: a different stored version answers 409.
     */
    public static class TestimonyUpdateRequest extends DtoTestimony {
        private boolean numberSent;
        private boolean flaggedSent;
        private boolean verifiedSent;
        private boolean versionSent;

        @Override
        @Schema(description = "Number of the testimony", requiredMode = Schema.RequiredMode.REQUIRED)
        public int getNumber() {
            return super.getNumber();
        }

        @Override
        public void setNumber(int number) {
            numberSent = true;
            super.setNumber(number);
        }

        @Override
        @Schema(description = "Flagged testimony", requiredMode = Schema.RequiredMode.REQUIRED)
        public boolean isFlagged() {
            return super.isFlagged();
        }

        @Override
        public void setFlagged(boolean flagged) {
            flaggedSent = true;
            super.setFlagged(flagged);
        }

        @Override
        @Schema(description = "Verified testimony", requiredMode = Schema.RequiredMode.REQUIRED)
        public boolean isVerified() {
            return super.isVerified();
        }

        @Override
        public void setVerified(boolean verified) {
            verifiedSent = true;
            super.setVerified(verified);
        }

        @Override
        @Schema(description = "Version read from the testimony (optimistic lock): 409 when it is no longer the "
                + "stored version", requiredMode = Schema.RequiredMode.REQUIRED)
        public int getVersion() {
            return super.getVersion();
        }

        @Override
        public void setVersion(int version) {
            versionSent = true;
            super.setVersion(version);
        }

        /** Throws a 400 naming every required field the body did not send. */
        void requireComplete() {
            RequiredFields.check()
                    .present(numberSent, "number")
                    .present(flaggedSent, "flagged")
                    .present(verifiedSent, "verified")
                    .present(versionSent, "version")
                    .orThrow();
        }
    }

    /**
     * Body of the bare create: the same fields as {@link DtoTestimony}, with the deed required.
     * A testimony is a certified copy of a deed (CU07 / CU08), so it cannot exist without one
     * (issue #655). The UI creates testimonies through {@code POST /{idDeed}/generate}.
     */
    public static class TestimonyCreateRequest extends DtoTestimony {
        @Override
        @NotNull
        @Schema(description = "Deed this testimony copies; `idDeed` must exist (404 if it does not)",
                requiredMode = Schema.RequiredMode.REQUIRED)
        public DtoDeed getDeed() {
            return super.getDeed();
        }
    }

    private final QueryTestimoniesUseCase queryTestimonies;
    private final ManageTestimoniesUseCase manageTestimonies;

    public TestimonyController(
            QueryTestimoniesUseCase queryTestimonies,
            ManageTestimoniesUseCase manageTestimonies) {
        this.queryTestimonies = queryTestimonies;
        this.manageTestimonies = manageTestimonies;
    }

    @GetMapping
    @Operation(summary = "Get all testimony")
    public ResponseEntity<List<DtoTestimony>> getAll() {
        return ResponseEntity.ok(queryTestimonies.findAll().stream().map(TestimonyController::toDto).toList());
    }

    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Not found")
    })
    @GetMapping("/{id}")
    @Operation(summary = "Get testimony by ID")
    public ResponseEntity<DtoTestimony> getById(@PathVariable Integer id) {
        return queryTestimonies.findById(id)
                .map(TestimonyController::toDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Invalid request (the deed or its idDeed is missing)"),
            @ApiResponse(responseCode = "404", description = "Deed not found"),
            @ApiResponse(responseCode = "409", description = "Conflict")
    })
    @PostMapping
    @Operation(summary = "Create testimony")
    public ResponseEntity<DtoTestimony> create(@Valid @RequestBody TestimonyCreateRequest dto) {
        return switch (manageTestimonies.create(toView(dto))) {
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
            @ApiResponse(responseCode = "400", description = "Empty or incomplete body: number, flagged, verified, and version are "
                    + "required"),
            @ApiResponse(responseCode = "404", description = "Not found"),
            @ApiResponse(responseCode = "409", description = "version is not the stored one: another user modified the testimony")
    })
    @PutMapping("/{id}")
    @Operation(summary = "Update testimony",
            description = "Replaces the testimony. number, flagged, verified, and version are required (400 if "
                    + "any of them is missing); notes are stored as sent, and a missing deed keeps the current one. "
                    + "version is the one that was read: a mismatch with the stored version responds 409 (optimistic lock).")
    public ResponseEntity<Void> update(@PathVariable Integer id, @Valid @RequestBody TestimonyUpdateRequest dto) {
        dto.requireComplete();
        return switch (manageTestimonies.update(id, toView(dto))) {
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
            @ApiResponse(responseCode = "404", description = "Not found"),
            @ApiResponse(responseCode = "409", description = "The testimony has registry movements or issued copies (issue #1364)")
    })
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete testimony",
            description = "Deletes a testimony that has no registry movements and no issued copies. Otherwise "
                    + "answers 409 with the reason and keeps everything: they are part of the deed's history.")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        return switch (manageTestimonies.delete(id)) {
            case DeleteResult.Deleted ignored -> ResponseEntity.noContent().build();
            case DeleteResult.NotFound ignored -> throw new TestimonyNotFoundException();
            case DeleteResult.InUse inUse -> throw new TestimonyConflictException(inUse.message());
            case DeleteResult.Conflict conflict -> throw new TestimonyConflictException(conflict.message());
        };
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "The deed is not in status 'Firmada'"),
            @ApiResponse(responseCode = "404", description = "Deed not found")
    })
    @PostMapping("/{idDeed}/generate")
    @Operation(summary = "Generate a testimony from a signed deed",
            description = "Generates a testimony with a number assigned by the system from a deed "
                    + "'Firmada'")
    public ResponseEntity<DtoTestimony> generate(@PathVariable Integer idDeed) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(manageTestimonies.generate(idDeed)));
    }

    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Testimony not found")
    })
    @PostMapping("/{id}/verify")
    @Operation(summary = "Check testimony",
            description = "Records the verification of a testimony, marking whether it was observed and why")
    public ResponseEntity<DtoTestimony> verify(@PathVariable Integer id, @Valid @RequestBody DtoTestimony dto) {
        return ResponseEntity.ok(toDto(manageTestimonies.verify(id, dto.isFlagged(), dto.getNotes())));
    }
}
