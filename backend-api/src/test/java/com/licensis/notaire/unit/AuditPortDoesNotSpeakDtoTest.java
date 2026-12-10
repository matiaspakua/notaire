package com.licensis.notaire.unit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #2485, audit context: ports and use cases do not speak {@code dto.DtoAuditRecord}.
 */
@DisplayName("Audit application does not speak a legacy web DTO (#2485)")
class AuditPortDoesNotSpeakDtoTest {

    @Test
    void auditApplicationSourcesDoNotImportTheDtoPackage() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.resolve("backend-api/src/main/java/com/licensis/notaire/application"))) {
            files.filter(path -> path.toString().contains("/audit/") && path.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            String source = Files.readString(path);
                            if (source.contains("com.licensis.notaire.dto")) {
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
    void theAuditViewLivesInTheDomain() throws IOException {
        String source = Files.readString(repoRoot().resolve(
                "backend-api/src/main/java/com/licensis/notaire/domain/audit/AuditRecordView.java"));
        assertThat(source).contains("package com.licensis.notaire.domain.audit;");
        assertThat(source).contains("idAuditRecord", "operationDetail", "module");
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
