package com.licensis.notaire.unit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeLegacyMapper;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProcedureTypeSerializationTest {

    @Test
    @DisplayName("Should not serialize lazy workflowDefinition association to JSON")
    void shouldNotSerializeLazyWorkflowDefinitionAssociationToJson() throws Exception {
        ProcedureType type = new ProcedureType();
        type.setIdProcedureType(1);
        type.setName("Compraventa");
        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setId(1);
        definition.setName("Standard management workflow");
        type.setWorkflowDefinition(definition);

        String json = new ObjectMapper().writeValueAsString(ProcedureTypeLegacyMapper.toDto(type));

        assertThat(json).doesNotContain("\"workflowDefinition\":");
        assertThat(json).contains("\"name\":\"Compraventa\"");
        assertThat(json).contains("\"workflowDefinitionId\":1");
    }
}
