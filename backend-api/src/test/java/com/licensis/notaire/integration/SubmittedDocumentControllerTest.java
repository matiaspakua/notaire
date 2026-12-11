package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.text.SimpleDateFormat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.adapter.out.persistence.document.DocumentType;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.repository.SubmittedDocumentRepository;
import com.licensis.notaire.adapter.out.persistence.document.DocumentTypeRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.repository.ProcedureRepository;

@SpringBootTest
@ActiveProfiles("test-h2")
@DisplayName("SubmittedDocument controller — create/update/delete via DTO")
class SubmittedDocumentControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProcedureTypeRepository procedureTypeRepository;

    @Autowired
    private ProcedureRepository procedureRepository;

    @Autowired
    private SubmittedDocumentRepository submittedDocumentRepository;

    @Autowired
    private DocumentTypeRepository documentTypeRepository;

    private MockMvc mockMvc;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private Integer createDocumentType(boolean expires, Integer dueDays, String deliveredBy) {
        DocumentType type = new DocumentType();
        type.setName("Type SubmittedDocumentControllerTest " + System.nanoTime());
        type.setExpires(expires);
        type.setDueDays(dueDays);
        type.setDeliveredBy(deliveredBy);
        type.setEnabled(true);
        type = documentTypeRepository.save(type);
        return type.getIdDocumentType();
    }

    private Integer createProcedure() {
        ProcedureType type = new ProcedureType();
        type.setName("Procedure SubmittedDocumentControllerTest");
        type.setEnabled(true);
        type.setIsArchived(false);
        type.setIsRegistered(false);
        type.setAssociatesProperties(false);
        type = procedureTypeRepository.save(type);

        Procedure procedure = new Procedure();
        procedure.setFkIdProcedureType(type);
        procedure = procedureRepository.save(procedure);
        return procedure.getIdProcedure();
    }

    @Test
    @DisplayName("Should return 201 when creating a submitted document with typeId, date, and delivered")
    void shouldCreateSubmittedDocumentWithDtoFields() throws Exception {
        String body = """
                {"typeId": %d, "procedureId": %d, "date": "2024-06-01", "delivered": false}
                """.formatted(createDocumentType(false, null, "Cliente"), createProcedure());

        mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSubmittedDocument").isNumber())
                .andExpect(jsonPath("$.delivered").value(false));
    }

    @Test
    @DisplayName("Should return 201 when creating a submitted document with delivered true")
    void shouldCreateSubmittedDocumentDelivered() throws Exception {
        String body = """
                {"typeId": %d, "procedureId": %d, "date": "2024-07-15", "delivered": true}
                """.formatted(createDocumentType(false, null, "Cliente"), createProcedure());

        mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.delivered").value(true));
    }

    @Test
    @DisplayName("Should return 201 when creating submitted document linked to a procedure with deliveredBy")
    void shouldCreateSubmittedDocumentLinkedToProcedure() throws Exception {
        Integer procedureId = createProcedure();
        String body = """
                {"typeId": %d, "date": "2024-06-01", "delivered": false, "procedureId": %d,
                 "deliveredBy": "Entidad Externa"}
                """.formatted(createDocumentType(false, null, "Cliente"), procedureId);

        MvcResult result = mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSubmittedDocument").isNumber())
                .andReturn();

        Integer id = mapper.readTree(result.getResponse().getContentAsString())
                .get("idSubmittedDocument").asInt();
        var saved = submittedDocumentRepository.findById(id).orElseThrow();
        assertThat(saved.getFkIdProcedure().getIdProcedure()).isEqualTo(procedureId);
        assertThat(saved.getDeliveredBy()).isEqualTo("Entidad Externa");
    }

    @Test
    @DisplayName("Should inherit expires, dueDays and deliveredBy from document type and compute dateDue")
    void shouldInheritDueFieldsFromDocumentType() throws Exception {
        Integer typeId = createDocumentType(true, 5, "Escribano");
        String body = """
                {"typeId": %d, "procedureId": %d, "date": "2024-01-01", "delivered": false}
                """.formatted(typeId, createProcedure());

        MvcResult result = mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = mapper.readTree(result.getResponse().getContentAsString())
                .get("idSubmittedDocument").asInt();
        var saved = submittedDocumentRepository.findById(id).orElseThrow();
        assertThat(saved.getExpires()).isTrue();
        assertThat(saved.getDueDays()).isEqualTo(5);
        assertThat(saved.getDeliveredBy()).isEqualTo("Escribano");
        assertThat(saved.getDateDue()).isEqualTo(new SimpleDateFormat("yyyy-MM-dd").parse("2024-01-06"));
    }

    @Test
    @DisplayName("Should not compute dateDue when document type does not expires")
    void shouldNotComputeDateDueWhenTypeDoesNotExpires() throws Exception {
        Integer typeId = createDocumentType(false, null, "Cliente");
        String body = """
                {"typeId": %d, "procedureId": %d, "date": "2024-01-01", "delivered": false}
                """.formatted(typeId, createProcedure());

        MvcResult result = mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = mapper.readTree(result.getResponse().getContentAsString())
                .get("idSubmittedDocument").asInt();
        var saved = submittedDocumentRepository.findById(id).orElseThrow();
        assertThat(saved.getExpires()).isFalse();
        assertThat(saved.getDateDue()).isNull();
        assertThat(saved.getDeliveredBy()).isEqualTo("Cliente");
    }

    @Test
    @DisplayName("Should let an explicit deliveredBy override the value inherited from document type")
    void shouldLetExplicitDeliveredByOverrideDocumentType() throws Exception {
        Integer typeId = createDocumentType(false, null, "Escribano");
        String body = """
                {"typeId": %d, "procedureId": %d, "date": "2024-01-01", "delivered": false,
                 "deliveredBy": "Entidad Externa"}
                """.formatted(typeId, createProcedure());

        MvcResult result = mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = mapper.readTree(result.getResponse().getContentAsString())
                .get("idSubmittedDocument").asInt();
        var saved = submittedDocumentRepository.findById(id).orElseThrow();
        assertThat(saved.getDeliveredBy()).isEqualTo("Entidad Externa");
    }

    @Test
    @DisplayName("Should list a document with its type name, date and linked procedure")
    void shouldListDocumentWithTypeDateAndProcedure() throws Exception {
        Integer typeId = createDocumentType(false, null, "Cliente");
        Integer procedureId = createProcedure();
        String body = """
                {"typeId": %d, "date": "2026-06-01", "delivered": true, "procedureId": %d, "name": "Listed document"}
                """.formatted(typeId, procedureId);
        MvcResult created = mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        Integer id = mapper.readTree(created.getResponse().getContentAsString()).get("idSubmittedDocument").asInt();

        MvcResult list = mockMvc.perform(get("/api/v1/submitted-documents")).andExpect(status().isOk()).andReturn();

        var content = mapper.readTree(list.getResponse().getContentAsString()).get("content");
        var row = java.util.stream.StreamSupport
                .stream(content.spliterator(), false)
                .filter(node -> node.get("idSubmittedDocument").asInt() == id).findFirst().orElseThrow();
        assertThat(row.get("type").get("idDocumentType").asInt()).isEqualTo(typeId);
        assertThat(row.get("date").asText()).isEqualTo("2026-06-01");
        assertThat(row.get("delivered").asBoolean()).isTrue();
        assertThat(row.get("procedureId").asInt()).isEqualTo(procedureId);
    }

    @Test
    @DisplayName("Should return 200 when listing submitted documents")
    void shouldListSubmittedDocuments() throws Exception {
        mockMvc.perform(get("/api/v1/submitted-documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    @DisplayName("Should return 200 and update the submitted document")
    void shouldUpdateSubmittedDocument() throws Exception {
        String createBody = """
                {"typeId": %d, "procedureId": %d, "date": "2024-01-01", "delivered": false}
                """.formatted(createDocumentType(false, null, "Cliente"), createProcedure());

        MvcResult result = mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        Integer id = mapper.readTree(response).get("idSubmittedDocument").asInt();

        String updateBody = """
                {"typeId": null, "date": "2024-12-31", "delivered": true}
                """;

        mockMvc.perform(put("/api/v1/submitted-documents/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should return 404 when updating a missing submitted document")
    void shouldReturn404WhenUpdatingMissingDocument() throws Exception {
        String body = """
                {"typeId": null, "date": "2024-01-01", "delivered": false}
                """;

        mockMvc.perform(put("/api/v1/submitted-documents/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should return 200 and delete an existing submitted document")
    void shouldDeleteSubmittedDocument() throws Exception {
        String createBody = """
                {"typeId": %d, "procedureId": %d, "date": "2024-05-10", "delivered": false}
                """.formatted(createDocumentType(false, null, "Cliente"), createProcedure());

        MvcResult result = mockMvc.perform(post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = mapper.readTree(result.getResponse().getContentAsString())
                .get("idSubmittedDocument").asInt();

        mockMvc.perform(delete("/api/v1/submitted-documents/" + id))
                .andExpect(status().isNoContent());
    }
}
