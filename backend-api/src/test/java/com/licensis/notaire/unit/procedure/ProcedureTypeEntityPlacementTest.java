package com.licensis.notaire.unit.procedure;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The procedure-type JPA entity lives in the persistence slice (issue #2348, ADR-037). */
@DisplayName("Procedure type entity placement (issue #2348)")
class ProcedureTypeEntityPlacementTest {

    @Test
    @DisplayName("the JPA type is in the slice and the legacy class is gone")
    void livesInTheSlice() throws Exception {
        Path entity = Path.of(
                "src/main/java/com/licensis/notaire/adapter/out/persistence/procedure/ProcedureType.java");
        String source = Files.readString(entity);

        assertThat(source).contains("package com.licensis.notaire.adapter.out.persistence.procedure");
        assertThat(source).doesNotContain("fasterxml");
        assertThat(source).doesNotContain("jakarta.xml");
        assertThat(source).doesNotContain("OneToMany");
        assertThat(source).doesNotContain("BusinessConstants");
        assertThat(Path.of("src/main/java/com/licensis/notaire/business/ProcedureType.java")).doesNotExist();
    }
}
