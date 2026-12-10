package com.licensis.notaire.application.port.in.audit;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.licensis.notaire.application.port.out.audit.AuditRecordOpsPort.PageResult;
import com.licensis.notaire.domain.audit.AuditRecordView;

/**
 * Read-side inbound port for audit log queries (issue #578 / CU23).
 */
public interface QueryAuditRecordsUseCase {

    List<AuditRecordView> findAll();

    PageResult search(
            String module, Integer idUser, LocalDate from, LocalDate to, int page, int size, String sort);

    Optional<AuditRecordView> findById(Integer id);

    List<AuditRecordView> findByUserId(Integer idUser);
}
