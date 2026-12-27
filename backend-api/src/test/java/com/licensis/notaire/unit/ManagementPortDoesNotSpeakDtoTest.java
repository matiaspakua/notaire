package com.licensis.notaire.unit;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.licensis.notaire.domain.history.HistorySummaryView;
import com.licensis.notaire.domain.management.ManagementCaseSummaryView;
import com.licensis.notaire.domain.management.ManagementCaseSummaryView.CaseDeedView;
import com.licensis.notaire.domain.management.ManagementCaseSummaryView.CaseDocumentView;
import com.licensis.notaire.domain.management.ManagementCaseSummaryView.CaseTestimonyView;
import com.licensis.notaire.domain.management.ManagementFinancialSummaryView;
import com.licensis.notaire.domain.management.ManagementSummaryView;
import com.licensis.notaire.dto.DtoCaseDeed;
import com.licensis.notaire.dto.DtoCaseDocument;
import com.licensis.notaire.dto.DtoCaseTestimony;
import com.licensis.notaire.dto.DtoHistorySummary;
import com.licensis.notaire.dto.DtoManagementCaseSummary;
import com.licensis.notaire.dto.DtoManagementFinancialSummary;
import com.licensis.notaire.dto.DtoManagementSummary;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Management application does not speak a legacy web DTO (#2485)")
class ManagementPortDoesNotSpeakDtoTest {

    @Test
    void managementApplicationSourcesDoNotImportTheDtoPackage() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.resolve(
                "backend-api/src/main/java/com/licensis/notaire/application"))) {
            files.filter(path -> path.toString().contains("/management/") && path.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            if (Files.readString(path).contains("com.licensis.notaire.dto")) {
                                offenders.add(root.relativize(path).toString());
                            }
                        } catch (IOException ex) {
                            throw new IllegalStateException(ex);
                        }
                    });
        }
        assertThat(offenders).isEmpty();
    }

    @Test
    void managementDtosRoundTripThroughTheDomainViews() {
        ObjectMapper json = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        LocalDate date = java.time.Instant.ofEpochMilli(1_700_000_000_000L).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        DtoManagementSummary summary = new DtoManagementSummary(4, 12, "Deed", date, "Draft", 2, "n");
        ManagementSummaryView summaryView = json.convertValue(summary, ManagementSummaryView.class);
        DtoManagementSummary summaryBack = json.convertValue(summaryView, DtoManagementSummary.class);
        assertThat(summaryView.heading()).isEqualTo("Deed");
        assertThat(summaryBack.number()).isEqualTo(12);
        assertThat(summaryBack.dateStart()).isEqualTo(date);
        assertThat(summaryBack.procedureCount()).isEqualTo(2);

        DtoHistorySummary history = new DtoHistorySummary(3, date, "seen", 4, 8, "Draft");
        HistorySummaryView historyView = json.convertValue(history, HistorySummaryView.class);
        DtoHistorySummary historyBack = json.convertValue(historyView, DtoHistorySummary.class);
        assertThat(historyView.statusManagementName()).isEqualTo("Draft");
        assertThat(historyBack.idHistory()).isEqualTo(3);
        assertThat(historyBack.date()).isEqualTo(date);
        assertThat(historyBack.managementId()).isEqualTo(4);

        DtoManagementFinancialSummary money = new DtoManagementFinancialSummary(
                4, new BigDecimal("10.50"), new BigDecimal("4.00"), new BigDecimal("6.50"));
        ManagementFinancialSummaryView moneyView = json.convertValue(money, ManagementFinancialSummaryView.class);
        DtoManagementFinancialSummary moneyBack = json.convertValue(moneyView, DtoManagementFinancialSummary.class);
        assertThat(moneyBack.pendingBalance()).isEqualByComparingTo("6.50");
        assertThat(moneyView.totalBudgeted()).isEqualByComparingTo("10.50");

        LocalDate due = LocalDate.of(2026, 12, 10);
        DtoManagementCaseSummary caseSummary = new DtoManagementCaseSummary(
                4, 12, "Deed",
                List.of(new DtoCaseDeed(5, 9, "open", List.of(new DtoCaseTestimony(8, 1, true, false, "INSCRIPTO", 2)))),
                List.of(new DtoCaseDocument(6, "id", "DNI", 7, true, false, false, true, false, due)));
        ManagementCaseSummaryView caseView = json.convertValue(caseSummary, ManagementCaseSummaryView.class);
        DtoManagementCaseSummary caseBack = json.convertValue(caseView, DtoManagementCaseSummary.class);
        CaseDeedView deed = caseView.deeds().get(0);
        CaseTestimonyView testimony = deed.testimonies().get(0);
        CaseDocumentView document = caseView.documents().get(0);
        assertThat(testimony.state()).isEqualTo("INSCRIPTO");
        assertThat(document.dateDue()).isEqualTo(due);
        assertThat(caseBack.deeds().get(0).testimonies().get(0).copies()).isEqualTo(2);
        assertThat(caseBack.documents().get(0).dateDue()).isEqualTo(due);
        assertThat(caseBack.documents().get(0).delivered()).isTrue();
    }

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isRegularFile(dir.resolve("CONSTITUTION.md"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repo root not found");
        }
        return dir;
    }
}
