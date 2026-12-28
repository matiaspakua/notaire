package com.licensis.notaire.testing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * HTTP fixtures for the protocol-number tests of issue #2614.
 */
public final class ProtocolNumberHttp {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private ProtocolNumberHttp() {
    }

    public static int createNotary(MockMvc mockMvc, String identificationNumber, int registration) throws Exception {
        String body = """
                {"firstName": "Notary", "lastName": "Protocol", "identificationNumber": "%s",
                 "isClient": false, "notaryRegistrationNumber": %d,
                 "identificationType": {"idIdentificationType": 1}}
                """.formatted(identificationNumber, registration);
        return idOf(postJson(mockMvc, "/api/v1/people", body), "personId");
    }

    public static int createFolioType(MockMvc mockMvc, String name, boolean auxiliary) throws Exception {
        String body = """
                {"name": "%s", "enabled": true, "isAuxiliary": %s}
                """.formatted(name, auxiliary);
        return idOf(postJson(mockMvc, "/api/v1/folio-types", body), "idFolioType");
    }

    public static int createFolio(MockMvc mockMvc, int number, int year, String status, int typeId, int notaryId)
            throws Exception {
        MvcResult result = postFolio(mockMvc, number, year, status, typeId, notaryId, null);
        if (result.getResponse().getStatus() != 201) {
            throw new IllegalStateException("folio create failed: " + result.getResponse().getStatus()
                    + " " + result.getResponse().getContentAsString());
        }
        return MAPPER.readTree(result.getResponse().getContentAsString()).get("idFolio").asInt();
    }

    public static MvcResult postFolio(
            MockMvc mockMvc, int number, int year, String status, int typeId, int notaryId, Integer deedId)
            throws Exception {
        String deed = deedId == null ? "null" : deedId.toString();
        String body = """
                {"number": %d, "year": %d, "status": "%s", "typeFolioId": %d, "notaryId": %d, "deedId": %s}
                """.formatted(number, year, status, typeId, notaryId, deed);
        return mockMvc.perform(post("/api/v1/folios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static MvcResult putFolio(
            MockMvc mockMvc, int id, int number, int year, String status, int typeId, int notaryId, Integer deedId)
            throws Exception {
        String deed = deedId == null ? "null" : deedId.toString();
        String body = """
                {"number": %d, "year": %d, "status": "%s", "typeFolioId": %d, "notaryId": %d, "deedId": %s}
                """.formatted(number, year, status, typeId, notaryId, deed);
        return mockMvc.perform(put("/api/v1/folios/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static MvcResult deleteFolio(MockMvc mockMvc, int id) throws Exception {
        return mockMvc.perform(delete("/api/v1/folios/" + id)).andReturn();
    }

    public static MvcResult getFolio(MockMvc mockMvc, int id) throws Exception {
        return mockMvc.perform(get("/api/v1/folios/" + id)).andReturn();
    }

    public static MvcResult folioInUse(MockMvc mockMvc, int id) throws Exception {
        return mockMvc.perform(get("/api/v1/folios/" + id + "/in-use")).andReturn();
    }

    public static MvcResult postDeed(MockMvc mockMvc, int number, Integer folioId, String notes) throws Exception {
        String folio = folioId == null ? "null" : folioId.toString();
        String notesJson = notes == null ? "null" : "\"" + notes + "\"";
        String body = """
                {"number": %d, "dateDeedrecording": "2026-06-01", "body": "Protocol deed %d",
                 "status": "Sin Firmar", "idFolio": %s, "notes": %s}
                """.formatted(number, number, folio, notesJson);
        return mockMvc.perform(post("/api/v1/deeds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static int createDeed(MockMvc mockMvc, int number, int folioId) throws Exception {
        MvcResult result = postDeed(mockMvc, number, folioId, null);
        if (result.getResponse().getStatus() != 201) {
            throw new IllegalStateException("deed create failed: " + result.getResponse().getStatus()
                    + " " + result.getResponse().getContentAsString());
        }
        return MAPPER.readTree(result.getResponse().getContentAsString()).get("idDeed").asInt();
    }

    public static MvcResult putDeed(MockMvc mockMvc, int id, int number, Integer folioId) throws Exception {
        String folio = folioId == null ? "null" : folioId.toString();
        String body = """
                {"number": %d, "dateDeedrecording": "2026-06-01", "body": "Protocol deed %d",
                 "status": "Sin Firmar", "idFolio": %s}
                """.formatted(number, number, folio);
        return mockMvc.perform(put("/api/v1/deeds/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static MvcResult searchDeeds(MockMvc mockMvc, int number) throws Exception {
        return mockMvc.perform(get("/api/v1/deeds/search").param("number", String.valueOf(number))).andReturn();
    }

    public static MvcResult startAuxiliary(MockMvc mockMvc, int folioId, String body) throws Exception {
        String json = """
                {"idFolio": %d, "body": "%s"}
                """.formatted(folioId, body);
        return mockMvc.perform(post("/api/v1/auxiliary-protocol/deeds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andReturn();
    }

    public static MvcResult getFolioType(MockMvc mockMvc, int id) throws Exception {
        return mockMvc.perform(get("/api/v1/folio-types/" + id)).andReturn();
    }

    public static MvcResult putFolioType(MockMvc mockMvc, int id, String name, boolean auxiliary, int version)
            throws Exception {
        String body = """
                {"name": "%s", "enabled": true, "isAuxiliary": %s, "version": %d}
                """.formatted(name, auxiliary, version);
        return mockMvc.perform(put("/api/v1/folio-types/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static JsonNode json(MvcResult result) throws Exception {
        return MAPPER.readTree(result.getResponse().getContentAsString());
    }

    public static int deedCount(JdbcTemplate jdbc) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM deeds", Integer.class);
        return count == null ? 0 : count;
    }

    public static Integer folioDeedId(JdbcTemplate jdbc, int folioId) {
        return jdbc.queryForObject("SELECT fk_id_deed FROM folios WHERE id = ?", Integer.class, folioId);
    }

    public static Integer folioNumber(JdbcTemplate jdbc, int folioId) {
        return jdbc.queryForObject("SELECT number FROM folios WHERE id = ?", Integer.class, folioId);
    }

    public static boolean folioExists(JdbcTemplate jdbc, int folioId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM folios WHERE id = ?", Integer.class, folioId);
        return count != null && count == 1;
    }

    public static int deedsWithNumber(JdbcTemplate jdbc, int number) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM deeds WHERE number = ?", Integer.class, number);
        return count == null ? 0 : count;
    }

    private static MvcResult postJson(MockMvc mockMvc, String path, String body) throws Exception {
        MvcResult result = mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
        if (result.getResponse().getStatus() != 201) {
            throw new IllegalStateException(path + " failed: " + result.getResponse().getStatus()
                    + " " + result.getResponse().getContentAsString());
        }
        return result;
    }

    private static int idOf(MvcResult result, String field) throws Exception {
        return MAPPER.readTree(result.getResponse().getContentAsString()).get(field).asInt();
    }
}
