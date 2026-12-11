package com.licensis.notaire.integration;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.adapter.out.persistence.document.DocumentType;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.adapter.out.persistence.document.DocumentTypeRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.HashMap;
import java.util.Map;

@SpringBootTest
@ActiveProfiles("test-h2")
@Transactional
@DisplayName("CU39 — Document cost template by procedure type (Issue #823)")
class DocumentCostTemplateControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProcedureTypeRepository procedureTypeRepository;

    @Autowired
    private DocumentTypeRepository documentTypeRepository;

    private MockMvc mockMvc;
    private final ObjectMapper mapper = new ObjectMapper();

    private ProcedureType procedureType;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        procedureType = procedureTypeRepository.findById(1).orElseThrow();
    }

    @Test
    @DisplayName("POST /api/v1/document-cost-templates returns 400 for empty body (#655)")
    void shouldRejectEmptyCreateBody() throws Exception {
        mockMvc.perform(post("/api/v1/document-cost-templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private DocumentType createDocumentType(String name) {
        DocumentType documentType = new DocumentType();
        documentType.setName(name);
        documentType.setExpires(false);
        documentType.setDeliveredBy("Cliente");
        documentType.setReturned(false);
        documentType.setEnabled(true);
        return documentTypeRepository.save(documentType);
    }

    private String createCostBody(Integer idDocumentType, java.math.BigDecimal fixedAmount, java.math.BigDecimal variablePercentage) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("idProcedureType", procedureType.getIdProcedureType());
        body.put("idDocumentType", idDocumentType);
        body.put("fixedAmount", fixedAmount);
        body.put("variablePercentage", variablePercentage);
        return mapper.writeValueAsString(body);
    }

    @Test
    @DisplayName("Should return costs by procedure type")
    void shouldReturnCostsByProcedureType() throws Exception {
        DocumentType documentType = createDocumentType("Previous deed");

        mockMvc.perform(post("/api/v1/document-cost-templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createCostBody(documentType.getIdDocumentType(), new java.math.BigDecimal("2000"), null)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/document-cost-templates/procedure-types/" + procedureType.getIdProcedureType()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fixedAmount").value(new java.math.BigDecimal("2000")));
    }

    @Test
    @DisplayName("Should return an empty list when no costs are defined")
    void shouldReturnEmptyListWhenNoCostsDefined() throws Exception {
        mockMvc.perform(get("/api/v1/document-cost-templates/procedure-types/" + procedureType.getIdProcedureType()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
