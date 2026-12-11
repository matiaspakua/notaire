package com.licensis.notaire.adapter.out.report;

import com.licensis.notaire.application.usecase.report.ReportLocaleFormats;

import com.licensis.notaire.application.port.in.payment.BudgetSummary;
import com.licensis.notaire.application.port.in.payment.GetBudgetSummaryUseCase;
import com.licensis.notaire.application.port.out.report.ReportDocument;
import com.licensis.notaire.application.port.out.report.ReportDocument.Column;
import com.licensis.notaire.application.port.out.report.ReportDocument.Field;
import com.licensis.notaire.application.port.out.report.ReportDocument.Fields;
import com.licensis.notaire.application.port.out.report.ReportDocument.Identity;
import com.licensis.notaire.application.port.out.report.ReportDocument.Section;
import com.licensis.notaire.application.port.out.report.ReportDocument.Table;
import com.licensis.notaire.business.Budget;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.adapter.out.persistence.document.DocumentType;
import com.licensis.notaire.business.HistoryOrder;
import com.licensis.notaire.business.Item;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.business.ProcedureTemplate;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.adapter.out.persistence.property.Property;
import com.licensis.notaire.business.SubmittedDocument;
import com.licensis.notaire.domain.item.TypeItem;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.repository.BudgetRepository;
import com.licensis.notaire.repository.DeedManagementRepository;
import com.licensis.notaire.repository.HistoryRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.repository.ProcedureTemplateRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.repository.SubmittedDocumentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Builds the {@link ReportDocument}s of the six reports that used to be JasperReports
 * templates over the legacy schema (issue #567), reading the current domain model.
 *
 * <p>Each method loads one aggregate inside a read-only transaction and fails with
 * {@link ResourceNotFoundException} (HTTP 404) when it does not exist. Budget totals come
 * from the CU47 budget summary so the report and the payment screens agree.
 */
@Component
@Transactional(readOnly = true)
public class ReportDocumentFactory {

    static final String NOT_RECORDED = ReportLocaleFormats.NOT_RECORDED;
    private static final String PAYMENT_PENDING = "Payment pending";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BudgetRepository budgetRepository;
    private final ProcedureRepository procedureRepository;
    private final ProcedureTypeRepository procedureTypeRepository;
    private final ProcedureTemplateRepository procedureTemplateRepository;
    private final DeedManagementRepository deedManagementRepository;
    private final HistoryRepository historyRepository;
    private final SubmittedDocumentRepository submittedDocumentRepository;
    private final GetBudgetSummaryUseCase budgetSummary;

    public ReportDocumentFactory(BudgetRepository budgetRepository, ProcedureRepository procedureRepository,
            ProcedureTypeRepository procedureTypeRepository,
            ProcedureTemplateRepository procedureTemplateRepository,
            DeedManagementRepository deedManagementRepository, HistoryRepository historyRepository,
            SubmittedDocumentRepository submittedDocumentRepository, GetBudgetSummaryUseCase budgetSummary) {
        this.budgetRepository = budgetRepository;
        this.procedureRepository = procedureRepository;
        this.procedureTypeRepository = procedureTypeRepository;
        this.procedureTemplateRepository = procedureTemplateRepository;
        this.deedManagementRepository = deedManagementRepository;
        this.historyRepository = historyRepository;
        this.submittedDocumentRepository = submittedDocumentRepository;
        this.budgetSummary = budgetSummary;
    }

    /**
     * Budget with its charge lines, total and pending balance (CU01); with
     * {@code withProperties} it also lists the properties of the budget's procedures.
     */
    public ReportDocument budget(Integer idBudget, boolean withProperties) {
        Budget budget = budgetRepository.findById(idBudget)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found with ID: " + idBudget));
        List<Procedure> procedures = procedureRepository.findByFkIdBudgetIdBudget(idBudget);
        BudgetSummary summary = budgetSummary.summary(idBudget);

        List<Field> fields = new ArrayList<>(List.of(
                new Field("Number of budget", String.valueOf(budget.getNumber())),
                new Field("Issue date", day(budget.getDate())),
                new Field("Client", fullName(budget.getFkIdPerson())),
                new Field("Heading", orNotRecorded(budget.getHeading())),
                new Field("Procedure", joinedOr(procedureTypeNames(procedures), "Without associated procedures")),
                new Field("Management", summary.managementNumber() == null
                        ? "Without management assigned"
                        : summary.managementNumber() + " - " + orNotRecorded(summary.managementHeading())),
                new Field("Status", orNotRecorded(budget.getStatus()))));
        if (withProperties) {
            fields.add(new Field("Property amount", money(budget.getPropertyAmount())));
        }

        // Same item source as the CU47 total (BudgetLookupAdapter), so the lines add up to it.
        List<Item> items = budget.getItemList() == null ? List.of() : budget.getItemList();
        List<List<String>> itemRows = items.stream()
                .sorted(Comparator.comparing(Item::getIdItem, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(item -> List.of(
                        orNotRecorded(item.getName()),
                        item.getType() == TypeItem.DESCUENTO ? "Discount" : "Charge",
                        money(item.getValue()),
                        item.getPercentage() == null ? "-" : item.getPercentage() + " %"))
                .toList();

        List<Section> sections = new ArrayList<>();
        sections.add(new Fields("Budget details", fields));
        if (withProperties) {
            sections.add(new Table("Properties",
                    List.of(Column.left("Cadastral nomenclature", 2), Column.left("Address", 3),
                            Column.right("Fiscal appraisal", 1.5f)),
                    distinct(procedures.stream().map(Procedure::getFkIdProperty).toList(), Property::getIdProperty)
                            .stream()
                            .map(property -> List.of(
                                    orNotRecorded(property.getCadastralDesignation()),
                                    orNotRecorded(property.getAddress()),
                                    money(property.getFiscalAppraisal())))
                            .toList(),
                    "No associated properties", List.of()));
        }
        sections.add(new Table("Concepts",
                List.of(Column.left("Concept", 3), Column.left("Type", 1), Column.right("Amount", 1.4f),
                        Column.right("Percentage", 1)),
                itemRows, "No concepts recorded",
                List.of(new Field("Total", money(summary.total())),
                        new Field("Pending balance", money(summary.pendingBalance())))));

        return new ReportDocument("Budget N° " + budget.getNumber(),
                withProperties ? "Budget with properties (CU01)" : "Budget (CU01)", sections,
                Identity.of(withProperties ? "CU01-properties" : "CU01",
                        "budget-" + budget.getNumber(), null));
    }

    /** Documents a procedure type requires, from its procedure template (CU03). */
    public ReportDocument procedureDocuments(String procedureTypeName) {
        ProcedureType type = procedureTypeRepository.findFirstByNameOrderByIdProcedureTypeAsc(procedureTypeName)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Procedure type not found: " + procedureTypeName));

        List<List<String>> rows = procedureTemplateRepository
                .findByProcedureTypeIdProcedureType(type.getIdProcedureType()).stream()
                .map(ProcedureTemplate::getDocumentType)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(DocumentType::getName, Comparator.nullsLast(String::compareTo)))
                .map(document -> List.of(
                        orNotRecorded(document.getName()),
                        yesNo(document.getExpires()),
                        document.getDueDays() == null ? NOT_RECORDED : String.valueOf(document.getDueDays()),
                        orNotRecorded(document.getDeliveredBy())))
                .toList();

        return new ReportDocument("Documents by procedure: " + type.getName(), "Document list (CU03)",
                List.of(
                        new Fields("Procedure type", List.of(
                                new Field("Procedure type", type.getName()),
                                new Field("Is archived", yesNo(type.getIsArchived())),
                                new Field("Is registered", yesNo(type.getIsRegistered())),
                                new Field("Associates properties", yesNo(type.getAssociatesProperties())),
                                new Field("Notes", orNotRecorded(type.getNotes())))),
                        new Table("Required documents",
                                List.of(Column.left("Document type", 3), Column.left("Expires", 1),
                                        Column.right("Validity days", 1.2f), Column.left("Delivered by", 2)),
                                rows, "The procedure type does not have documents in its template", List.of())),
                Identity.of("CU03", "procedure-" + type.getName(), null));
    }

    /** State history of a management, oldest first (CU13). */
    public ReportDocument managementHistory(Integer idManagement) {
        DeedManagement management = deedManagementRepository.findById(idManagement)
                .orElseThrow(() -> new ResourceNotFoundException("Management not found with ID: " + idManagement));
        List<Procedure> procedures = procedureRepository.findByFkIdManagementIdManagement(idManagement);

        List<List<String>> rows = historyRepository.findByFkIdManagementIdManagement(idManagement).stream()
                .sorted(HistoryOrder.CHRONOLOGICAL)
                .map(entry -> List.of(
                        day(entry.getDate()),
                        entry.getFkIdManagementStatus() == null
                                ? NOT_RECORDED : orNotRecorded(entry.getFkIdManagementStatus().getName()),
                        orNotRecorded(entry.getNotes())))
                .toList();

        return new ReportDocument("History of Management N° " + management.getNumber(), "History of management (CU13)",
                List.of(
                        new Fields("Management details", List.of(
                                new Field("Management", String.valueOf(management.getNumber())),
                                new Field("Heading", orNotRecorded(management.getHeading())),
                                new Field("Current status", management.getFkIdManagementStatus() == null
                                        ? NOT_RECORDED : management.getFkIdManagementStatus().getName()),
                                new Field("Start date", day(management.getDateStart())),
                                new Field("Notary", fullName(management.getFkIdNotaryPerson())),
                                new Field("Reference clients",
                                        joinedOr(clientNames(procedures), NOT_RECORDED)),
                                new Field("Procedures", joinedOr(procedureTypeNames(procedures), "Without procedures")),
                                new Field("Notes", orNotRecorded(management.getNotes())))),
                        new Table("Status history",
                                List.of(Column.left("Date", 1), Column.left("Status", 1.5f),
                                        Column.left("Notes", 4)),
                                rows, "No recorded movements", List.of())),
                Identity.of("CU13", "management-" + management.getNumber(), null));
    }

    /** Expiry, payment and management context of one submitted document (CU42). */
    public ReportDocument submittedDocumentExpiry(Integer idSubmittedDocument) {
        SubmittedDocument document = submittedDocumentRepository.findById(idSubmittedDocument)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Submitted document not found with ID: " + idSubmittedDocument));
        Procedure procedure = document.getFkIdProcedure();
        DeedManagement management = procedure == null ? null : procedure.getFkIdManagement();
        Person client = procedure == null || procedure.getFkIdBudget() == null
                ? null : procedure.getFkIdBudget().getFkIdPerson();

        return new ReportDocument("Expiration of submitted document", "Documents due (CU42)", List.of(
                new Fields("Document", List.of(
                        new Field("Document", orNotRecorded(document.getName())),
                        new Field("Document type", document.getDocumentType() == null
                                ? NOT_RECORDED : orNotRecorded(document.getDocumentType().getName())),
                        new Field("Delivered by", orNotRecorded(document.getDeliveredBy())),
                        new Field("Prepared", yesNo(document.getPrepared())),
                        new Field("Flagged", yesNo(Boolean.TRUE.equals(document.getFlagged()))),
                        new Field("Card number", document.getCardNumber() == null
                                ? NOT_RECORDED : String.valueOf(document.getCardNumber())),
                        new Field("Entry date", day(document.getDateEntry())),
                        new Field("Exit date", day(document.getDateExit())))),
                new Fields("Expiration", List.of(
                        new Field("Expires", yesNo(document.getExpires())),
                        new Field("Date of expiration", day(document.getDateDue())),
                        new Field("Status", expiryStatus(document.getDateDue())),
                        new Field("Release date", day(document.getDateReleased())))),
                new Fields("Payment", List.of(
                        new Field("Amount due", document.getAmountToPay() == null
                                ? "Not recorded" : money(document.getAmountToPay())),
                        new Field("Payment date", paymentDate(document)))),
                new Fields("Management", List.of(
                        new Field("Management N°", management == null ? NOT_RECORDED : String.valueOf(management.getNumber())),
                        new Field("Heading", management == null ? NOT_RECORDED : orNotRecorded(management.getHeading())),
                        new Field("Procedure", procedure == null || procedure.getFkIdProcedureType() == null
                                ? NOT_RECORDED : procedure.getFkIdProcedureType().getName()),
                        new Field("Reference client", fullName(client))))),
                Identity.of("CU42", "submitted-document-" + idSubmittedDocument, null));
    }

    /** Amounts owed for the documents submitted under a management number (CU09). */
    public ReportDocument documentDebt(Integer managementNumber) {
        List<DeedManagement> managements = deedManagementRepository.findAllByNumber(managementNumber);
        if (managements.isEmpty()) {
            throw new ResourceNotFoundException("Management not found with number: " + managementNumber);
        }

        List<List<String>> rows = new ArrayList<>();
        BigDecimal owed = BigDecimal.ZERO;
        for (DeedManagement management : sortedById(managements)) {
            List<SubmittedDocument> documents = submittedDocumentRepository
                    .findByFkIdProcedureFkIdManagementIdManagement(management.getIdManagement());
            for (SubmittedDocument document : documents) {
                Procedure procedure = document.getFkIdProcedure();
                rows.add(List.of(
                        procedure == null || procedure.getFkIdProcedureType() == null
                                ? NOT_RECORDED : procedure.getFkIdProcedureType().getName(),
                        orNotRecorded(document.getName()),
                        document.getAmountToPay() == null ? "Not recorded" : money(document.getAmountToPay()),
                        paymentDate(document)));
                if (document.getAmountToPay() != null && document.getDatePayment() == null) {
                    owed = owed.add(document.getAmountToPay());
                }
            }
        }

        return new ReportDocument("Debt of documents - Management N° " + managementNumber,
                "Document debt (CU09)", List.of(
                        new Fields("Management", List.of(
                                new Field("Management N°", String.valueOf(managementNumber)),
                                new Field("Heading", joinedOr(managements.stream()
                                        .map(DeedManagement::getHeading).filter(Objects::nonNull)
                                        .distinct().toList(), NOT_RECORDED)))),
                        new Table("Documents",
                                List.of(Column.left("Procedure", 2), Column.left("Document", 2.5f),
                                        Column.right("Amount", 1.3f), Column.left("Payment date", 1.3f)),
                                rows, "The management does not have submitted documents",
                                List.of(new Field("Total owed", money(owed))))),
                Identity.of("CU09", "management-" + managementNumber, null));
    }

    private static List<DeedManagement> sortedById(List<DeedManagement> managements) {
        return managements.stream()
                .sorted(Comparator.comparing(DeedManagement::getIdManagement,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private static String paymentDate(SubmittedDocument document) {
        if (document.getDatePayment() != null) {
            return day(document.getDatePayment());
        }
        boolean owes = document.getAmountToPay() != null && document.getAmountToPay().signum() > 0;
        return owes ? PAYMENT_PENDING : NOT_RECORDED;
    }

    static String expiryStatus(Date dateDue) {
        if (dateDue == null) {
            return "No expiration recorded";
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), localDate(dateDue));
        if (days < 0) {
            long overdue = -days;
            return "Expired " + overdue + (overdue == 1 ? " day" : " days") + " ago";
        }
        if (days == 0) {
            return "Expires today";
        }
        return "Expires in " + days + (days == 1 ? " day" : " days");
    }

    private static List<String> procedureTypeNames(List<Procedure> procedures) {
        return procedures.stream()
                .map(Procedure::getFkIdProcedureType)
                .filter(Objects::nonNull)
                .map(ProcedureType::getName)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private static List<String> clientNames(List<Procedure> procedures) {
        return procedures.stream()
                .map(Procedure::getFkIdBudget)
                .filter(Objects::nonNull)
                .map(Budget::getFkIdPerson)
                .filter(Objects::nonNull)
                .map(ReportDocumentFactory::fullName)
                .distinct()
                .toList();
    }

    private static <T, K> List<T> distinct(List<T> values, Function<T, K> key) {
        Map<K, T> byKey = new LinkedHashMap<>();
        for (T value : values) {
            if (value != null) {
                byKey.putIfAbsent(key.apply(value), value);
            }
        }
        return List.copyOf(byKey.values());
    }

    private static String joinedOr(List<String> values, String fallback) {
        return values.isEmpty() ? fallback : String.join(", ", values);
    }

    static String fullName(Person person) {
        if (person == null) {
            return NOT_RECORDED;
        }
        String name = (Objects.toString(person.getFirstName(), "") + " "
                + Objects.toString(person.getLastName(), "")).trim();
        return name.isEmpty() ? NOT_RECORDED : name;
    }

    static String orNotRecorded(String value) {
        return value == null || value.isBlank() ? NOT_RECORDED : value;
    }

    static String yesNo(boolean value) {
        return value ? "Yes" : "No";
    }

    static String day(Date date) {
        return date == null ? NOT_RECORDED : DAY.format(localDate(date));
    }

    /** {@code java.sql.Date} does not support {@code toInstant()}; both kinds are mapped here. */
    private static LocalDate localDate(Date date) {
        if (date instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Amounts in the Argentine format used across the UI: {@code $ 1.234,56}. */
    static String money(BigDecimal amount) {
        return ReportLocaleFormats.money(amount);
    }
}
