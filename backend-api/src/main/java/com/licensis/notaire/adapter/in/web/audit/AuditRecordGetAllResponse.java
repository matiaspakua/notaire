package com.licensis.notaire.adapter.in.web.audit;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.application.port.out.audit.AuditRecordOpsPort.PageResult;
import com.licensis.notaire.domain.audit.AuditRecordView;
import com.licensis.notaire.dto.DtoAuditRecord;

/**
 * Wraps either a flat list or a paginated page while serializing as the legacy JSON shapes (#577).
 */
public final class AuditRecordGetAllResponse {

    private static final ObjectMapper JSON = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final Object body;

    private AuditRecordGetAllResponse(Object body) {
        this.body = body;
    }

    static DtoAuditRecord toDto(AuditRecordView view) {
        return JSON.convertValue(view, DtoAuditRecord.class);
    }

    public static AuditRecordGetAllResponse flat(List<AuditRecordView> records) {
        return new AuditRecordGetAllResponse(records.stream().map(AuditRecordGetAllResponse::toDto).toList());
    }

    public static AuditRecordGetAllResponse page(PageResult page) {
        List<DtoAuditRecord> content = page.content().stream().map(AuditRecordGetAllResponse::toDto).toList();
        return new AuditRecordGetAllResponse(new AuditRecordPageResponse(
                content,
                page.number(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()));
    }

    @JsonValue
    public Object json() {
        return body;
    }
}
