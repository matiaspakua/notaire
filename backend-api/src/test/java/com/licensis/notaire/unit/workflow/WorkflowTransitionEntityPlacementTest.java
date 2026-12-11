package com.licensis.notaire.unit.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The workflow-transition JPA entity lives in the persistence slice (issue #2348, ADR-037). */
@DisplayName("Workflow transition entity placement (issue #2348)")
class WorkflowTransitionEntityPlacementTest {

    @Test
    @DisplayName("the JPA type is in the slice and the legacy class is gone")
    void livesInTheSlice() throws Exception {
        Path entity = Path.of(
                "src/main/java/com/licensis/notaire/adapter/out/persistence/workflow/WorkflowTransition.java");
        String source = Files.readString(entity);

        assertThat(source).contains("package com.licensis.notaire.adapter.out.persistence.workflow");
        assertThat(source).doesNotContain("fasterxml");
        assertThat(source).doesNotContain("OneToMany");
        assertThat(Path.of("src/main/java/com/licensis/notaire/business/WorkflowTransition.java")).doesNotExist();
    }
}
