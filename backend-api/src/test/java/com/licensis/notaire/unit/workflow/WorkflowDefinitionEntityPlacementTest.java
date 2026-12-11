package com.licensis.notaire.unit.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The workflow-definition JPA entity lives in the persistence slice (issue #2348, ADR-037). */
@DisplayName("Workflow definition entity placement (issue #2348)")
class WorkflowDefinitionEntityPlacementTest {

    @Test
    @DisplayName("the JPA type is in the slice and the legacy class is gone")
    void livesInTheSlice() throws Exception {
        Path entity = Path.of(
                "src/main/java/com/licensis/notaire/adapter/out/persistence/workflow/WorkflowDefinition.java");
        Path legacy = Path.of("src/main/java/com/licensis/notaire/business/WorkflowDefinition.java");
        String source = Files.readString(entity);

        assertThat(source).contains("package com.licensis.notaire.adapter.out.persistence.workflow");
        assertThat(source).doesNotContain("fasterxml");
        assertThat(source).doesNotContain("OneToMany");
        assertThat(legacy).doesNotExist();
    }
}
