package com.licensis.notaire.unit;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #2485, item context: the outbound port speaks a domain enum, not {@code dto.TypeItem}.
 */
@DisplayName("Item port does not speak a legacy web DTO (#2485)")
class ItemPortDoesNotSpeakDtoTest {

    @Test
    void theItemPortDoesNotImportTheDtoPackage() throws Exception {
        String source = Files.readString(source("backend-api/src/main/java/com/licensis/notaire/application/port/out/item/ItemOpsPort.java"));
        assertThat(source).doesNotContain("com.licensis.notaire.dto");
    }

    @Test
    void theItemTypeLivesInTheDomainAndKeepsTheStoredNames() throws Exception {
        String source = Files.readString(source("backend-api/src/main/java/com/licensis/notaire/domain/item/TypeItem.java"));
        assertThat(source).contains("package com.licensis.notaire.domain.item;");
        assertThat(source).contains("NORMAL", "DESCUENTO", "RECARGO");
    }

    private static Path source(String relative) {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isRegularFile(dir.resolve("CONSTITUTION.md"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repo root not found from " + Path.of("").toAbsolutePath());
        }
        return dir.resolve(relative);
    }
}
