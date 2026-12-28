package com.licensis.notaire.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Every production writer of an item, a procedure link, a document cost or a
 * budget must go through {@code BudgetMoneyGuard}. A new writer that skips it
 * fails and is named. Issue #2616.
 */
@DisplayName("Budget write paths use the money guard (#2616)")
class BudgetWritePathsArchitectureTest {

    private static final Path MAIN = modulePath("src/main/java/com/licensis/notaire");
    private static final List<String> WRITERS = List.of(
            "adapter/out/persistence/item/ItemOpsAdapter.java",
            "adapter/out/persistence/budget/BudgetTemplateService.java",
            "adapter/out/persistence/budget/BudgetCatalogItemsService.java",
            "adapter/out/persistence/budget/BudgetOpsAdapter.java",
            "adapter/out/persistence/person/PersonOpsAdapter.java",
            "adapter/out/persistence/document/ExternalEntityDocumentService.java",
            "adapter/out/persistence/document/SubmittedDocumentPersistenceAdapter.java",
            "adapter/out/persistence/procedure/ProcedureOpsAdapter.java",
            "adapter/out/persistence/management/ManagementOpsAdapter.java",
            "application/usecase/payment/ProcessPaymentService.java",
            "application/usecase/payment/EditPaymentService.java");

    @Test
    @DisplayName("everyKnownMoneyWriterCallsTheGuard")
    void everyKnownMoneyWriterCallsTheGuard() throws IOException {
        List<String> missing = new ArrayList<>();
        for (String writer : WRITERS) {
            String source = Files.readString(MAIN.resolve(writer));
            if (!source.contains("BudgetMoneyGuard") && !source.contains("lockBudget")
                    && !source.contains("lockCharges")) {
                missing.add(writer);
            }
        }
        assertThat(missing).as("writers that skip the budget money guard").isEmpty();
    }

    @Test
    @DisplayName("aBadSampleWriterWithoutTheGuardIsCaught")
    void aBadSampleWriterWithoutTheGuardIsCaught() throws IOException {
        Path sample = modulePath("src/test/resources/architecture/bad-budget-writer.java.txt");
        String source = Files.readString(sample);
        assertThat(source).contains("itemRepository.save");
        assertThat(source).doesNotContain("BudgetMoneyGuard");
        assertThat(unguardedWriters(modulePath("src/test/resources/architecture")))
                .contains("bad-budget-writer.java.txt");
    }

    @Test
    @DisplayName("aNewProductionWriterWithoutTheGuardIsNamed")
    void aNewProductionWriterWithoutTheGuardIsNamed() throws IOException {
        List<String> unguarded = unguardedWriters(MAIN);
        assertThat(unguarded).as("production writers without the guard").isEmpty();
    }

    private static Path modulePath(String relative) {
        Path direct = Path.of(relative);
        if (Files.exists(direct)) {
            return direct;
        }
        return Path.of("backend-api").resolve(relative);
    }

    private static List<String> unguardedWriters(Path root) throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(path -> path.toString().endsWith(".java") || path.toString().endsWith(".txt"))
                    .forEach(path -> {
                        try {
                            String source = Files.readString(path);
                            boolean writes = source.contains("itemRepository.save")
                                    || source.contains("budgetRepository.save")
                                    || source.contains("budgetRepository.delete")
                                    || source.contains("procedureRepository.save")
                                    || source.contains("submittedDocumentRepository.save")
                                    || source.contains("setAmountToPay");
                            boolean guarded = source.contains("BudgetMoneyGuard")
                                    || source.contains("lockBudget")
                                    || source.contains("lockCharges");
                            if (writes && !guarded) {
                                found.add(path.getFileName().toString());
                            }
                        } catch (IOException e) {
                            throw new IllegalStateException(path.toString(), e);
                        }
                    });
        }
        return found;
    }
}
