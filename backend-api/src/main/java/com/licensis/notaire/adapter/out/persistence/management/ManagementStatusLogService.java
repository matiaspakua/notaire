package com.licensis.notaire.adapter.out.persistence.management;

import com.licensis.notaire.application.calendar.OfficeCalendar;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatus;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.business.History;
import com.licensis.notaire.business.HistoryOrder;
import com.licensis.notaire.repository.HistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CU13 - Writes and reads the status history for a management.
 */
@Service
public class ManagementStatusLogService {

    private final HistoryRepository historyRepository;
    private final OfficeCalendar officeCalendar;

    public ManagementStatusLogService(HistoryRepository historyRepository, OfficeCalendar officeCalendar) {
        this.historyRepository = historyRepository;
        this.officeCalendar = officeCalendar;
    }

    /**
     * Appends the management's current status to History (create, valid
     * transition, archive, or other status write paths).
     */
    @Transactional
    public History registerStatus(DeedManagement management, String notes) {
        ManagementStatus currentStatus = management.getFkIdManagementStatus();
        if (currentStatus == null) {
            throw new BusinessValidationException(
                    "Cannot register History: management " + management.getIdManagement()
                            + " has no status assigned");
        }

        History history = new History();
        history.setFkIdManagement(management);
        history.setFkIdManagementStatus(currentStatus);
        history.setDate(officeCalendar.today());
        history.setNotes(notes);

        return historyRepository.save(history);
    }

    /**
     * Returns the full History for the management, ordered chronologically.
     */
    @Transactional(readOnly = true)
    public List<History> getHistory(Integer idManagement) {
        List<History> history = historyRepository.findByFkIdManagementIdManagement(idManagement);
        return history.stream()
                .sorted(HistoryOrder.CHRONOLOGICAL)
                .toList();
    }
}
