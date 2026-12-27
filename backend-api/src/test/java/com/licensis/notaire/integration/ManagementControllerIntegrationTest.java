package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatus;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.business.Substitution;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusRepository;
import com.licensis.notaire.repository.DeedManagementRepository;
import com.licensis.notaire.repository.PersonRepository;
import com.licensis.notaire.repository.SubstitutionRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.testing.RequirementCoverage;

import java.util.Calendar;
import java.time.LocalDate;

@SpringBootTest
@ActiveProfiles("test-h2")
@RequirementCoverage({"CU02", "CU22"})
@DisplayName("Management controller — create validates data before hitting the database")
class ManagementControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ManagementStatusRepository managementStatusRepository;

    @Autowired
    private ProcedureTypeRepository procedureTypeRepository;

    @Autowired
    private ProcedureRepository procedureRepository;

    @Autowired
    private DeedManagementRepository deedManagementRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private SubstitutionRepository substitutionRepository;

    private MockMvc mockMvc;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private Integer createPerson() throws Exception {
        return createPerson("420" + (System.nanoTime() % 100000));
    }

    private Integer createPerson(String identificationNumber) throws Exception {
        String body = """
                {"firstName": "Notary IT", "lastName": "Management IT", "identificationNumber": "%s",
                 "isClient": false, "identificationType": {"idIdentificationType": 1}}
                """.formatted(identificationNumber);
        MvcResult result = mockMvc.perform(post("/api/v1/people")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("personId").asInt();
    }

    private Integer createBudget(Integer clientId) throws Exception {
        String body = """
                {"number": 1, "date": "2026-01-01", "heading": "Budget IT", "status": "PENDIENTE",
                 "person": {"personId": %d}}
                """.formatted(clientId);
        MvcResult result = mockMvc.perform(post("/api/v1/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("idBudget").asInt();
    }

    private Integer createManagementStatus() {
        ManagementStatus status = new ManagementStatus();
        status.setName("Status IT");
        return managementStatusRepository.save(status).getIdManagementStatus();
    }

    private Integer createProcedureType() {
        ProcedureType type = new ProcedureType();
        type.setName("Procedure IT");
        type.setEnabled(true);
        type.setIsArchived(false);
        type.setIsRegistered(false);
        type.setAssociatesProperties(false);
        return procedureTypeRepository.save(type).getIdProcedureType();
    }

    @Test
    @DisplayName("Should return 400 with a body, not a bare 500, when heading is missing")
    void shouldReturn400WhenHeadingIsMissing() throws Exception {
        Integer personId = createPerson();
        String body = """
                {"dateStart": "2026-01-01", "number": 9101,
                 "notaryPersonId": %d}
                """.formatted(personId);

        mockMvc.perform(post("/api/v1/managements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    @DisplayName("Should return 201 when creating a management with all required fields")
    void shouldCreateManagementWithValidData() throws Exception {
        Integer personId = createPerson();
        String body = """
                {"heading": "Management IT", "dateStart": "2026-01-01", "number": 9102,
                 "notaryPersonId": %d}
                """.formatted(personId);

        mockMvc.perform(post("/api/v1/managements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idManagement").isNumber());
    }

    @Test
    @DisplayName("Should return 400 from complete-case when a required dependency is missing")
    void shouldReturn400FromCompleteCaseWhenDependencyIsMissing() throws Exception {
        String body = """
                {"number": 9201, "heading": "Management IT"}
                """;

        mockMvc.perform(post("/api/v1/managements/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should create a management with its procedure when all case dependencies are provided")
    void shouldCreateCompleteCaseWithValidDependencies() throws Exception {
        Integer clientId = createPerson("42000010");
        Integer notaryId = createPerson("42000011");
        Integer budgetId = createBudget(clientId);
        Integer statusId = createManagementStatus();
        Integer typeProcedureId = createProcedureType();
        String body = """
                {"number": 9202, "heading": "Management IT", "budgetId": %d,
                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                """.formatted(budgetId, notaryId, statusId, typeProcedureId);

        MvcResult result = mockMvc.perform(post("/api/v1/managements/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idManagement").isNumber())
                .andReturn();
        Integer managementId = mapper.readTree(result.getResponse().getContentAsString()).get("idManagement").asInt();

        List<Procedure> procedures = procedureRepository.findByFkIdManagementIdManagement(managementId);
        assertThat(procedures).as("complete-case should persist a procedure linked to the management").hasSize(1);
        assertThat(procedures.get(0).getFkIdBudget())
                .as("the persisted procedure should carry the requested budgetId as its fkIdBudget")
                .isNotNull()
                .extracting("idBudget")
                .isEqualTo(budgetId);
    }

    @Test
    @DisplayName("Should return 404 when updating complete-case for a management that does not exist")
    void shouldReturn404WhenUpdatingCompleteCaseForMissingManagement() throws Exception {
        Integer clientId = createPerson("42000012");
        Integer notaryId = createPerson("42000013");
        Integer budgetId = createBudget(clientId);
        Integer statusId = createManagementStatus();
        Integer typeProcedureId = createProcedureType();
        String body = """
                {"number": 9203, "heading": "Management IT", "budgetId": %d,
                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                """.formatted(budgetId, notaryId, statusId, typeProcedureId);

        mockMvc.perform(put("/api/v1/managements/999999/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should update a management and its procedure when all case dependencies are provided")
    void shouldUpdateCompleteCaseWithValidDependencies() throws Exception {
        Integer clientId = createPerson("42000014");
        Integer notaryId = createPerson("42000015");
        Integer budgetId = createBudget(clientId);
        Integer statusId = createManagementStatus();
        Integer typeProcedureId = createProcedureType();
        String createBody = """
                {"number": 9204, "heading": "Management IT", "budgetId": %d,
                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                """.formatted(budgetId, notaryId, statusId, typeProcedureId);
        MvcResult created = mockMvc.perform(post("/api/v1/managements/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn();
        Integer managementId = mapper.readTree(created.getResponse().getContentAsString()).get("idManagement").asInt();

        String updateBody = """
                {"number": 9204, "heading": "Updated management IT", "budgetId": %d,
                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                """.formatted(budgetId, notaryId, statusId, typeProcedureId);

        mockMvc.perform(put("/api/v1/managements/" + managementId + "/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idManagement").value(managementId));
    }

    @Test
    @DisplayName("Should redirect a management to the substitute when the requested notary has an active substitution")
    void shouldRedirectToSubstituteWhenUpdatingManagementNotary() throws Exception {
        Integer clientId = createPerson("42000016");
        Integer notaryId = createPerson("42000017");
        Integer substituteId = createPerson("42000018");
        Integer budgetId = createBudget(clientId);
        Integer statusId = createManagementStatus();
        Integer typeProcedureId = createProcedureType();
        String createBody = """
                {"number": 9205, "heading": "Management IT", "budgetId": %d,
                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                """.formatted(budgetId, notaryId, statusId, typeProcedureId);
        MvcResult created = mockMvc.perform(post("/api/v1/managements/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn();
        Integer managementId = mapper.readTree(created.getResponse().getContentAsString()).get("idManagement").asInt();
        createActiveSubstitution(notaryId, substituteId);

        String updateBody = """
                {"number": 9205, "heading": "Management IT", "budgetId": %d,
                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                """.formatted(budgetId, notaryId, statusId, typeProcedureId);
        mockMvc.perform(put("/api/v1/managements/" + managementId + "/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk());

        DeedManagement management = deedManagementRepository.findById(managementId).orElseThrow();
        Person substitute = personRepository.findById(substituteId).orElseThrow();
        assertThat(management.getFkIdNotaryPerson().getPersonId())
                .as("the management should be redirected to the substitute, not the requested notary")
                .isEqualTo(substituteId);
        assertThat(management.getNotes())
                .as("the redirection should be recorded, identifying both notaries")
                .contains(substitute.getFirstName())
                .contains(substitute.getLastName());
    }

    @Test
    @DisplayName("Should redirect notary on plain POST create when an active substitution covers the requested notary")
    void shouldRedirectNotaryOnPlainCreateWhenActiveSubstitution() throws Exception {
        Integer notaryId = createPerson("42000019");
        Integer substituteId = createPerson("42000020");
        createActiveSubstitution(notaryId, substituteId);

        String body = """
                {"heading": "Plain create substitution IT", "number": 9301,
                 "notaryPersonId": %d}
                """.formatted(notaryId);

        MvcResult created = mockMvc.perform(post("/api/v1/managements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notaryPersonId").value(substituteId))
                .andReturn();

        Integer managementId = mapper.readTree(created.getResponse().getContentAsString())
                .get("idManagement").asInt();
        DeedManagement management = deedManagementRepository.findById(managementId).orElseThrow();
        Person substitute = personRepository.findById(substituteId).orElseThrow();
        assertThat(management.getFkIdNotaryPerson().getPersonId())
                .as("plain create must redirect to the substitute, not the requested notary")
                .isEqualTo(substituteId);
        assertThat(management.getNotes())
                .as("plain create must record the redirection identifying both notaries")
                .contains(substitute.getFirstName())
                .contains(substitute.getLastName());
    }

    @Test
    @DisplayName("Should redirect notary on plain PUT update when an active substitution covers the requested notary")
    void shouldRedirectNotaryOnPlainUpdateWhenActiveSubstitution() throws Exception {
        Integer initialNotaryId = createPerson("42000021");
        Integer requestedNotaryId = createPerson("42000022");
        Integer substituteId = createPerson("42000023");

        String createBody = """
                {"heading": "Plain update substitution IT", "number": 9302,
                 "notaryPersonId": %d}
                """.formatted(initialNotaryId);
        MvcResult created = mockMvc.perform(post("/api/v1/managements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn();
        Integer managementId = mapper.readTree(created.getResponse().getContentAsString())
                .get("idManagement").asInt();

        createActiveSubstitution(requestedNotaryId, substituteId);

        String updateBody = """
                {"heading": "Plain update substitution IT", "number": 9302,
                 "notaryPersonId": %d}
                """.formatted(requestedNotaryId);
        mockMvc.perform(put("/api/v1/managements/" + managementId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk());

        DeedManagement management = deedManagementRepository.findById(managementId).orElseThrow();
        Person substitute = personRepository.findById(substituteId).orElseThrow();
        assertThat(management.getFkIdNotaryPerson().getPersonId())
                .as("plain update must redirect to the substitute, not the requested notary")
                .isEqualTo(substituteId);
        assertThat(management.getNotes())
                .as("plain update must record the redirection identifying both notaries")
                .contains(substitute.getFirstName())
                .contains(substitute.getLastName());
    }

    private void createActiveSubstitution(Integer notaryId, Integer substituteId) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, -1);
        LocalDate dateStart = LocalDate.ofInstant(calendar.toInstant(), calendar.getTimeZone().toZoneId());
        calendar.add(Calendar.DAY_OF_MONTH, 2);
        LocalDate dateEnd = LocalDate.ofInstant(calendar.toInstant(), calendar.getTimeZone().toZoneId());

        Substitution substitution = new Substitution(null, dateStart, dateEnd);
        substitution.setFkIdSubstituted(personRepository.findById(notaryId).orElseThrow());
        substitution.setFkIdSubstitute(personRepository.findById(substituteId).orElseThrow());
        substitutionRepository.save(substitution);
    }
}
