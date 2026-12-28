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
 * Every production writer of a folio, a folio's deed, or a deed number must go
 * through {@code ProtocolNumberGuard}. A new writer that skips it fails and is
 * named. Issue #2614.
 */
@DisplayName("Protocol number write paths use the guard (#2614)")
class ProtocolNumberWritePathsArchitectureTest {

    private static final Path MAIN = modulePath("src/main/java/com/licensis/notaire");
    private static final List<String> WRITERS = List.of(
            "adapter/out/persistence/deed/DeedOpsAdapter.java",
            "adapter/out/persistence/deed/DeedService.java",
            "adapter/out/persistence/notebook/AuxiliaryProtocolService.java",
            "application/usecase/folio/FolioManagementService.java",
            "adapter/out/persistence/folio/FolioCatalogPersistenceAdapter.java",
            "adapter/out/persistence/folio/FolioTypePersistenceAdapter.java");

    @Test
    @DisplayName("everyKnownProtocolNumberWriterCallsTheGuard")
    void everyKnownProtocolNumberWriterCallsTheGuard() throws IOException {
        List<String> missing = new ArrayList<>();
        for (String writer : WRITERS) {
            String source = Files.readString(MAIN.resolve(writer));
            if (!source.contains("ProtocolNumberGuard")) {
                missing.add(writer);
            }
        }
        assertThat(missing).as("writers that skip the protocol number guard").isEmpty();
    }

    @Test
    @DisplayName("aBadSampleWriterWithoutTheGuardIsCaught")
    void aBadSampleWriterWithoutTheGuardIsCaught() throws IOException {
        Path sample = modulePath("src/test/resources/architecture/bad-protocol-number-writer.java.txt");
        String source = Files.readString(sample);
        assertThat(source).contains("folioRepository.save");
        assertThat(source).doesNotContain("ProtocolNumberGuard");
        assertThat(unguardedWriters(modulePath("src/test/resources/architecture")))
                .contains("bad-protocol-number-writer.java.txt");
    }

    @Test
    @DisplayName("aNewProductionWriterWithoutTheGuardIsNamed")
    void aNewProductionWriterWithoutTheGuardIsNamed() throws IOException {
        List<String> unguarded = unguardedWriters(MAIN);
        assertThat(unguarded).as("production writers without the guard").isEmpty();
    }

    @Test
    @DisplayName("notebookAndSigningWritersAreListedWithTheirReason")
    void notebookAndSigningWritersAreListedWithTheirReason() throws IOException {
        String notebook = Files.readString(MAIN.resolve("adapter/out/persistence/notebook/NotebookService.java"));
        String signing = Files.readString(MAIN.resolve("adapter/out/persistence/deed/DeedSigningService.java"));
        assertThat(notebook).contains("folioRepository.saveAll");
        assertThat(notebook).doesNotContain("setFkIdDeed");
        assertThat(notebook).doesNotContain("setNumber(folio");
        assertThat(signing).contains("deedRepository.save");
        assertThat(signing).doesNotContain("setNumber");
        assertThat(signing).doesNotContain("setFkIdDeed");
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
                            if (isExempt(path, source)) {
                                return;
                            }
                            boolean writes = writesProtocolNumbers(path, source);
                            boolean guarded = source.contains("ProtocolNumberGuard");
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

    private static boolean isExempt(Path path, String source) {
        String name = path.getFileName().toString();
        if ("NotebookService.java".equals(name)) {
            return !source.contains("setFkIdDeed") && !source.contains("deedRepository.save");
        }
        if ("DeedSigningService.java".equals(name)) {
            return !source.contains("setNumber") && !source.contains("setFkIdDeed");
        }
        return false;
    }

    private static boolean writesProtocolNumbers(Path path, String source) {
        String normalized = path.toString().replace('\\', '/');
        if (normalized.contains("/dto/") || normalized.contains("/business/")
                || normalized.endsWith("Mapper.java") || normalized.contains("/adapter/in/")) {
            return false;
        }
        boolean folioStore = source.contains("folioRepository.save")
                || source.contains("folioRepository.saveAll")
                || source.contains("folioRepository.delete");
        boolean folioUseCase = normalized.contains("/usecase/folio/FolioManagementService.java")
                && (source.contains("catalog.save") || source.contains("catalog.deleteById"));
        boolean deedNumber = source.contains("deedRepository.save")
                && (source.contains("setNumber") || source.contains("deed.setNumber")
                || normalized.endsWith("DeedService.java"));
        boolean typeProtocol = normalized.endsWith("FolioTypePersistenceAdapter.java")
                && source.contains("setIsAuxiliary");
        return folioStore || folioUseCase || deedNumber || typeProtocol;
    }
}
