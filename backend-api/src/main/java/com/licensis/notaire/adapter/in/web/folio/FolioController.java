package com.licensis.notaire.adapter.in.web.folio;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.licensis.notaire.adapter.in.web.support.CreatedResponses;
import com.licensis.notaire.adapter.in.web.support.DeedRef;
import com.licensis.notaire.adapter.in.web.support.NotaryRef;
import com.licensis.notaire.application.port.in.folio.ManageFoliosUseCase;
import com.licensis.notaire.application.port.in.folio.ManageFoliosUseCase.SaveFolioCommand;
import com.licensis.notaire.application.port.in.folio.QueryFoliosUseCase;
import com.licensis.notaire.domain.folio.Folio;
import com.licensis.notaire.exception.ErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * Folio instances. Calls inbound ports only; used-status lock and deed-link rules live in the use cases (issue #1727).
 */
@RestController
@RequestMapping("/api/v1/folios")
@Tag(name = "Folio", description = "API for managing folio")
public class FolioController {


    public record FolioTypeRef(Integer idFolioType, String name, String notes, boolean enabled, boolean isAuxiliary) {
        public static FolioTypeRef from(Folio folio) {
            if (folio == null || folio.folioTypeId() == null) {
                return null;
            }
            return new FolioTypeRef(
                    folio.folioTypeId(),
                    folio.folioTypeName(),
                    folio.folioTypeNotes(),
                    folio.folioTypeEnabled(),
                    folio.folioTypeAuxiliary());
        }
    }

    public record FolioResponse(
            Integer idFolio,
            int number,
            int year,
            String status,
            String notes,
            FolioTypeRef fkIdFolioType,
            NotaryRef fkIdNotaryPerson,
            DeedRef fkIdDeed,
            int version) {
        public static FolioResponse from(Folio folio) {
            NotaryRef notary = folio.notaryId() == null
                    ? null
                    : new NotaryRef(
                            folio.notaryId(),
                            folio.notaryFirstName(),
                            folio.notaryLastName(),
                            folio.notaryIdentificationNumber(),
                            folio.notaryRegistrationNumber());
            DeedRef deed = folio.deedId() == null
                    ? null
                    : new DeedRef(
                            folio.deedId(),
                            folio.deedNumber() == null ? 0 : folio.deedNumber(),
                            folio.deedStatus());
            return new FolioResponse(
                    folio.id(),
                    folio.number(),
                    folio.year(),
                    folio.status(),
                    folio.notes(),
                    FolioTypeRef.from(folio),
                    notary,
                    deed,
                    folio.version());
        }
    }

    record FolioRequest(
            int number,
            int year,
            @NotBlank String status,
            String notes,
            Integer typeFolioId,
            Integer notaryId,
            Integer deedId) {}

    private final QueryFoliosUseCase query;
    private final ManageFoliosUseCase manage;

    public FolioController(QueryFoliosUseCase query, ManageFoliosUseCase manage) {
        this.query = query;
        this.manage = manage;
    }

    private SaveFolioCommand toCommand(FolioRequest request) {
        return new SaveFolioCommand(
                request.number(),
                request.year(),
                request.status(),
                request.notes(),
                request.typeFolioId(),
                request.notaryId(),
                request.deedId());
    }

    @GetMapping
    @Operation(summary = "Get all folios")
    public ResponseEntity<List<FolioResponse>> getAll() {
        // Unexpected failures propagate to GlobalExceptionHandler (#579).
        return ResponseEntity.ok(query.findAll().stream().map(FolioResponse::from).toList());
    }

    @GetMapping("/search")
    @Operation(summary = "Search folios by status")
    public ResponseEntity<List<FolioResponse>> search(@RequestParam String status) {
        return ResponseEntity.ok(query.findByStatus(status).stream().map(FolioResponse::from).toList());
    }

    @GetMapping("/{id}/in-use")
    @Operation(summary = "Check whether a folio is in use")
    public ResponseEntity<Map<String, Boolean>> isInUse(@PathVariable Integer id) {
        return query.isInUse(id)
                .map(inUse -> ResponseEntity.ok(Map.of("inUse", inUse)))
                .orElse(ResponseEntity.notFound().build());
    }

    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "404", description = "Not found")
    })
    @GetMapping("/{id}")
    @Operation(summary = "Get folio by ID")
    public ResponseEntity<FolioResponse> getById(@PathVariable Integer id) {
        return query.findById(id)
                .map(folio -> ResponseEntity.ok(FolioResponse.from(folio)))
                .orElse(ResponseEntity.notFound().build());
    }

    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Created"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "409", description = "Folio or deed number taken (ErrorResponse, details.rule)", content = @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    @Operation(summary = "Create folio")
    public ResponseEntity<FolioResponse> create(@Valid @RequestBody FolioRequest request) {
        Folio saved = manage.create(toCommand(request));
        return CreatedResponses.of(FolioResponse.from(saved), "/api/v1/folios", saved.id());
        // FolioInvalid → FolioExceptionHandler; unexpected → GEH (#577/#579).
    }

    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "404", description = "Not found"),
        @ApiResponse(responseCode = "409", description = "Folio in use, or number taken (ErrorResponse, details.rule)", content = @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @Operation(summary = "Update folio")
    public ResponseEntity<FolioResponse> update(@PathVariable Integer id, @Valid @RequestBody FolioRequest request) {
        Folio saved = manage.update(id, toCommand(request));
        return ResponseEntity.ok(FolioResponse.from(saved));
        // FolioNotFound / InUse / Invalid → FolioExceptionHandler; other failures → GEH (#577/#579).
    }

    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Deleted"),
        @ApiResponse(responseCode = "404", description = "Not found"),
        @ApiResponse(responseCode = "409", description = "Folio in use (ErrorResponse, details.rule)", content = @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete folio")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        manage.delete(id);
        return ResponseEntity.noContent().build();
        // FolioNotFound / InUse → FolioExceptionHandler; other failures → GEH (#577/#579).
    }
}
