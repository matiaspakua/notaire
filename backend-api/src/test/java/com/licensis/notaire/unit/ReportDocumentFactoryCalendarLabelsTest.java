package com.licensis.notaire.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.licensis.notaire.adapter.out.report.ReportDocumentFactory;
import com.licensis.notaire.application.calendar.OfficeCalendar;
import com.licensis.notaire.application.port.in.payment.GetBudgetSummaryUseCase;
import com.licensis.notaire.application.port.out.report.ReportDocument;
import com.licensis.notaire.application.port.out.report.ReportDocument.Field;
import com.licensis.notaire.application.port.out.report.ReportDocument.Fields;
import com.licensis.notaire.application.port.out.report.ReportDocument.Table;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.business.History;
import com.licensis.notaire.business.SubmittedDocument;
import com.licensis.notaire.repository.BudgetRepository;
import com.licensis.notaire.repository.DeedManagementRepository;
import com.licensis.notaire.repository.HistoryRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.repository.ProcedureTemplateRepository;
import com.licensis.notaire.repository.SubmittedDocumentRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;

/**
 * Issue #2617: report labels stay the words main already printed. A type rename
 * must not leak into the CU13 column or the CU42 expiration field.
 */
@DisplayName("Report labels keep Date and Date of expiration (#2617)")
@ExtendWith(MockitoExtension.class)
class ReportDocumentFactoryCalendarLabelsTest {

    @Mock
    private BudgetRepository budgetRepository;
    @Mock
    private ProcedureRepository procedureRepository;
    @Mock
    private ProcedureTypeRepository procedureTypeRepository;
    @Mock
    private ProcedureTemplateRepository procedureTemplateRepository;
    @Mock
    private DeedManagementRepository deedManagementRepository;
    @Mock
    private HistoryRepository historyRepository;
    @Mock
    private SubmittedDocumentRepository submittedDocumentRepository;
    @Mock
    private GetBudgetSummaryUseCase budgetSummary;
    @Mock
    private OfficeCalendar officeCalendar;

    private ReportDocumentFactory reports;

    @BeforeEach
    void setUp() {
        reports = new ReportDocumentFactory(
                budgetRepository,
                procedureRepository,
                procedureTypeRepository,
                procedureTemplateRepository,
                deedManagementRepository,
                historyRepository,
                submittedDocumentRepository,
                org.mockito.Mockito.mock(com.licensis.notaire.repository.ItemRepository.class),
                budgetSummary,
                officeCalendar);
    }

    @Test
    @DisplayName("historyAndExpiryReportsKeepTheDateLabels")
    void historyAndExpiryReportsKeepTheDateLabels() {
        DeedManagement management = new DeedManagement();
        management.setIdManagement(7);
        management.setNumber(1001);
        management.setHeading("Sale");
        management.setDateStart(LocalDate.of(2026, 6, 16));
        History movement = new History();
        movement.setDate(LocalDate.of(2026, 6, 16));
        movement.setNotes("Opened");
        when(deedManagementRepository.findById(7)).thenReturn(Optional.of(management));
        when(procedureRepository.findByFkIdManagementIdManagement(7)).thenReturn(List.of());
        when(historyRepository.findByFkIdManagementIdManagement(7)).thenReturn(List.of(movement));

        ReportDocument history = reports.managementHistory(7);
        Table statusHistory = history.sections().stream()
                .filter(Table.class::isInstance)
                .map(Table.class::cast)
                .filter(table -> "Status history".equals(table.heading()))
                .findFirst()
                .orElseThrow();
        assertThat(statusHistory.columns().get(0).header()).isEqualTo("Date");
        assertThat(statusHistory.columns())
                .extracting(ReportDocument.Column::header)
                .doesNotContain("LocalDate");

        SubmittedDocument document = new SubmittedDocument();
        document.setIdSubmittedDocument(9);
        document.setName("Title deed");
        document.setDateDue(LocalDate.of(2026, 6, 20));
        when(submittedDocumentRepository.findById(9)).thenReturn(Optional.of(document));
        when(officeCalendar.today()).thenReturn(LocalDate.of(2026, 6, 16));

        ReportDocument expiry = reports.submittedDocumentExpiry(9);
        List<String> labels = expiry.sections().stream()
                .filter(Fields.class::isInstance)
                .map(Fields.class::cast)
                .flatMap(section -> section.fields().stream())
                .map(Field::label)
                .toList();
        assertThat(labels).contains("Date of expiration");
        assertThat(labels).doesNotContain("LocalDate of expiration");
    }
}
