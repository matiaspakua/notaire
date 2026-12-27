package com.licensis.notaire.adapter.in.web.document;

import com.licensis.notaire.application.calendar.OfficeCalendar;
import com.licensis.notaire.application.port.in.document.QueryUpcomingExpirationsUseCase;
import com.licensis.notaire.dto.DtoUpcomingExpiration;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/submitted-documents")
@Tag(name = "SubmittedDocument", description = "API for managing submitted documents")
public class UpcomingExpirationController {

    private final QueryUpcomingExpirationsUseCase queryUpcomingExpirations;
    private final OfficeCalendar officeCalendar;

    public UpcomingExpirationController(QueryUpcomingExpirationsUseCase queryUpcomingExpirations,
            OfficeCalendar officeCalendar) {
        this.queryUpcomingExpirations = queryUpcomingExpirations;
        this.officeCalendar = officeCalendar;
    }

    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "400", description = "The window of days is outside 1 to 365")
    })
    @GetMapping("/upcoming-expirations")
    @Operation(summary = "CU42 - Report upcoming expirations",
               description = "Submitted documents that expire between today and today plus 'days' days (default 30), "
                       + "not released, ordered by expiration date")
    public ResponseEntity<List<DtoUpcomingExpiration>> getUpcoming(
            @RequestParam(name = "days", required = false) Integer days) {
        return ResponseEntity.ok(queryUpcomingExpirations.findUpcoming(days, officeCalendar.today()));
    }
}
