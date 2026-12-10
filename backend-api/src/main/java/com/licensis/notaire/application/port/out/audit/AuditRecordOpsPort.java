package com.licensis.notaire.application.port.out.audit;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.licensis.notaire.domain.audit.AuditRecordView;

/**
 * Outbound ops port for audit queries (issue #1890).
 * View/DTO shapes only — no JPA entities or Spring Data Page/Pageable on the port.
 */
public interface AuditRecordOpsPort {

    record PageResult(
            List<AuditRecordView> content,
            int number,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last) {}

    List<AuditRecordView> findAll();

    PageResult search(
            String module, Integer idUser, LocalDate from, LocalDate to, int page, int size, String sort);

    Optional<AuditRecordView> findById(Integer id);

    List<AuditRecordView> findByUserId(Integer idUser);
}
