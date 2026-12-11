package com.licensis.notaire.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.business.Folio;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.adapter.out.persistence.folio.FolioType;
import com.licensis.notaire.adapter.out.persistence.identification.IdentificationType;
import com.licensis.notaire.repository.FolioRepository;
import com.licensis.notaire.repository.PersonRepository;
import com.licensis.notaire.adapter.out.persistence.folio.FolioTypeRepository;
import com.licensis.notaire.adapter.out.persistence.identification.IdentificationTypeRepository;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CU06 - Sign a deed (issue #832). Linking a Folio to an Deed has not REST endpoint yet
 * (deferred to issue #838), so tests assign it directly through the repository.
 */
@RequirementCoverage({"CU06"})
@DisplayName("DeedController#sign — CU06 integration tests")
class DeedSigningControllerIntegrationTest extends ServiceIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private FolioRepository folioRepository;

    @Autowired
    private FolioTypeRepository folioTypeRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private IdentificationTypeRepository identificationTypeRepository;

    private MockMvc mockMvc;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private int createDeed(String status) throws Exception {
        String body = """
                {
                  "number": %d,
                  "body": "Test deed for signing",
                  "status": "%s",
                  "dateDeedrecording": "2026-06-16"
                }
                """.formatted((int) (System.currentTimeMillis() % 1_000_000), status);
        MvcResult result = mockMvc.perform(post("/api/v1/deeds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = mapper.readTree(result.getResponse().getContentAsString());
        return node.get("idDeed").asInt();
    }

    private void assignFolio(int idDeed) {
        IdentificationType identificationType = new IdentificationType();
        identificationType.setName("DNI");
        identificationType = identificationTypeRepository.save(identificationType);

        Person notary = new Person();
        notary.setFirstName("Notary");
        notary.setLastName("Test");
        notary.setIdentificationNumber(String.valueOf(System.currentTimeMillis() % 100_000_000));
        notary.setIsClient(false);
        notary.setNotaryRegistrationNumber((int) (System.currentTimeMillis() % 10_000));
        notary.setFkIdIdentificationType(identificationType);
        notary = personRepository.save(notary);

        FolioType folioType = new FolioType();
        folioType.setName("Principal");
        folioType.setEnabled(true);
        folioType = folioTypeRepository.save(folioType);

        Folio folio = new Folio();
        folio.setNumber((int) (System.currentTimeMillis() % 1_000_000));
        folio.setYear(2026);
        folio.setStatus("New");
        folio.setFkIdNotaryPerson(notary);
        folio.setFkIdFolioType(folioType);
        folio.setFkIdDeed(new com.licensis.notaire.business.Deed(idDeed));
        folioRepository.save(folio);
    }

    @Test
    @DisplayName("Should sign a 'Sin Firmar' deed with a folio assigned")
    void shouldSignDeedUnsignedWithFolioAssigned() throws Exception {
        int idDeed = createDeed("Sin Firmar");
        assignFolio(idDeed);

        mockMvc.perform(post("/api/v1/deeds/" + idDeed + "/sign"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idDeed").value(idDeed))
                .andExpect(jsonPath("$.status").value("Firmada"));
    }

    @Test
    @DisplayName("Should reject signing when no folio is assigned")
    void shouldRejectSigningWhenNoFolioAssigned() throws Exception {
        int idDeed = createDeed("Sin Firmar");

        mockMvc.perform(post("/api/v1/deeds/" + idDeed + "/sign"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should reject signing an already 'Firmada' deed")
    void shouldRejectSigningAlreadySignedDeed() throws Exception {
        int idDeed = createDeed("Firmada");
        assignFolio(idDeed);

        mockMvc.perform(post("/api/v1/deeds/" + idDeed + "/sign"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 404 when signing a non-existing deed")
    void shouldReturn404WhenSigningNonExistingDeed() throws Exception {
        mockMvc.perform(post("/api/v1/deeds/99999/sign"))
                .andExpect(status().isNotFound());
    }
}
