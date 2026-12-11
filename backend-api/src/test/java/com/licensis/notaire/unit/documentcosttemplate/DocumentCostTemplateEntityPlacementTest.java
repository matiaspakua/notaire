package com.licensis.notaire.unit.documentcosttemplate;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The document-cost template JPA type lives in the persistence slice (issue #2348, ADR-037). */
@DisplayName("Document cost template entity placement (issue #2348)")
class DocumentCostTemplateEntityPlacementTest {

    @Test
    @DisplayName("the JPA type and its key are in the slice and the legacy classes are gone")
    void livesInTheSlice() throws Exception {
        Path entity = Path.of(
                "src/main/java/com/licensis/notaire/adapter/out/persistence/documentcosttemplate/DocumentCostTemplate.java");
        Path key = Path.of(
                "src/main/java/com/licensis/notaire/adapter/out/persistence/documentcosttemplate/DocumentCostTemplatePK.java");
        String source = Files.readString(entity);

        assertThat(source).contains("package com.licensis.notaire.adapter.out.persistence.documentcosttemplate");
        assertThat(source).doesNotContain("fasterxml");
        assertThat(source).doesNotContain("OneToMany");
        assertThat(Files.readString(key)).contains("class DocumentCostTemplatePK");
        assertThat(Path.of("src/main/java/com/licensis/notaire/business/DocumentCostTemplate.java")).doesNotExist();
        assertThat(Path.of("src/main/java/com/licensis/notaire/business/DocumentCostTemplatePK.java")).doesNotExist();
    }
}
