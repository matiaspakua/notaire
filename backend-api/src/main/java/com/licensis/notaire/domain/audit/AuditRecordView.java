package com.licensis.notaire.domain.audit;

import java.util.Date;

/**
 * Read model for an audit row (CU23). The web adapter turns this into the existing JSON DTO.
 * Field names match that document so the mapping does not rename anything.
 */
public record AuditRecordView(
        Integer idAuditRecord,
        String operationDetail,
        String module,
        Date date,
        UserView users) {

    public record UserView(
            Integer idUser,
            String name,
            String type,
            Boolean status,
            PersonView persons) {}

    public record PersonView(Integer id, String firstName, String lastName) {}
}
