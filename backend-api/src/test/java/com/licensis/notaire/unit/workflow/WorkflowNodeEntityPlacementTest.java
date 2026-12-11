package com.licensis.notaire.unit.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The workflow-node JPA entity lives in the persistence slice (issue #2348, ADR-037). */
@DisplayName("Workflow node entity placement (issue #2348)")
class WorkflowNodeEntityPlacementTest {

    @Test
    @DisplayName("the JPA type and its node-type enum are in the slice and the legacy classes are gone")
    void livesInTheSlice() throws Exception {
        Path entity = Path.of("src/main/java/com/licensis/notaire/adapter/out/persistence/workflow/WorkflowNode.java");
        Path kind = Path.of("src/main/java/com/licensis/notaire/adapter/out/persistence/workflow/WorkflowNodeType.java");
        String source = Files.readString(entity);

        assertThat(source).contains("package com.licensis.notaire.adapter.out.persistence.workflow");
        assertThat(source).doesNotContain("fasterxml");
        assertThat(source).doesNotContain("OneToMany");
        assertThat(Files.readString(kind)).contains("enum WorkflowNodeType");
        assertThat(Path.of("src/main/java/com/licensis/notaire/business/WorkflowNode.java")).doesNotExist();
        assertThat(Path.of("src/main/java/com/licensis/notaire/business/WorkflowNodeType.java")).doesNotExist();
    }
}
