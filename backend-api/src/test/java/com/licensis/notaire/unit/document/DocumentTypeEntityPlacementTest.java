package com.licensis.notaire.unit.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The document-type JPA entity lives in the persistence slice and carries no JSON annotations
 * (issue #2348, ADR-037).
 */
@DisplayName("Document type entity placement (issue #2348)")
class DocumentTypeEntityPlacementTest {

    @Test
    @DisplayName("the JPA type is in the slice and the legacy class is gone")
    void livesInTheSlice() throws Exception {
        Path entity = Path.of("src/main/java/com/licensis/notaire/adapter/out/persistence/document/DocumentType.java");
        Path legacy = Path.of("src/main/java/com/licensis/notaire/business/DocumentType.java");
        String source = Files.readString(entity);

        assertThat(source).contains("package com.licensis.notaire.adapter.out.persistence.document");
        assertThat(source).doesNotContain("fasterxml");
        assertThat(source).doesNotContain("jakarta.xml");
        assertThat(source).doesNotContain("OneToMany");
        assertThat(legacy).doesNotExist();
    }
}
