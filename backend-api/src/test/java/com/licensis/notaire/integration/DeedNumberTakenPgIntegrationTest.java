package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.licensis.notaire.testing.ProtocolNumberHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * A taken deed number is refused on every path, and a free scope still accepts it.
 * Issue #2614, scenarios 2, 5 and 6.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Taken deed numbers on PostgreSQL (#2614)")
class DeedNumberTakenPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("editingADeedToATakenNumberAnswers409AndChangesNothing")
    void editingADeedToATakenNumberAnswers409AndChangesNothing() throws Exception {
        Scope scope = newScope(false);
        int firstFolio = folio(scope, 1);
        int secondFolio = folio(scope, 2);
        ProtocolNumberHttp.createDeed(mockMvc, 1, firstFolio);
        int second = ProtocolNumberHttp.createDeed(mockMvc, 2, secondFolio);

        MvcResult refused = ProtocolNumberHttp.putDeed(mockMvc, second, 1, secondFolio);

        assertThat(refused.getResponse().getStatus()).isEqualTo(409);
        assertThat(jdbc.queryForObject("SELECT number FROM deeds WHERE id = ?", Integer.class, second)).isEqualTo(2);
    }

    @Test
    @DisplayName("linkingAFolioWhenTheDeedNumberIsTakenAnswers409AndChangesNothing")
    void linkingAFolioWhenTheDeedNumberIsTakenAnswers409AndChangesNothing() throws Exception {
        Scope scope = newScope(false);
        ProtocolNumberHttp.createDeed(mockMvc, 1, folio(scope, 1));
        int free = folio(scope, 2);
        int before = ProtocolNumberHttp.deedCount(jdbc);

        MvcResult refused = ProtocolNumberHttp.postDeed(mockMvc, 1, free, null);

        assertThat(refused.getResponse().getStatus()).isEqualTo(409);
        assertThat(ProtocolNumberHttp.deedCount(jdbc)).isEqualTo(before);
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, free)).isNull();
    }

    @Test
    @DisplayName("changingALinkedFoliosNotaryYearOrTypeAnswers409WhenTheNumberIsTakenThere")
    void changingALinkedFoliosNotaryYearOrTypeAnswers409WhenTheNumberIsTakenThere() throws Exception {
        Scope scope = newScope(false);
        int otherNotary = ProtocolNumberHttp.createNotary(
                mockMvc, "2614n" + (System.nanoTime() % 100000), (int) (System.nanoTime() % 100000));
        int auxType = ProtocolNumberHttp.createFolioType(mockMvc, "Aux " + System.nanoTime(), true);
        int firstFolio = folio(scope, 1);
        ProtocolNumberHttp.createDeed(mockMvc, 1, firstFolio);
        int moving = ProtocolNumberHttp.createFolio(mockMvc, 8, 2026, "Nuevo", scope.typeId, otherNotary);
        ProtocolNumberHttp.createDeed(mockMvc, 1, moving);

        MvcResult notary = ProtocolNumberHttp.putFolio(
                mockMvc, moving, 8, 2026, "Utilizado", scope.typeId, scope.notaryId, ProtocolNumberHttp.folioDeedId(jdbc, moving));
        assertThat(notary.getResponse().getStatus()).isEqualTo(409);
        assertThat(jdbc.queryForObject("SELECT fk_id_notary_person FROM folios WHERE id = ?", Integer.class, moving))
                .isEqualTo(otherNotary);

        MvcResult year = ProtocolNumberHttp.putFolio(
                mockMvc, moving, 8, 2027, "Utilizado", scope.typeId, otherNotary, ProtocolNumberHttp.folioDeedId(jdbc, moving));
        assertThat(year.getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT year_number FROM folios WHERE id = ?", Integer.class, moving))
                .isEqualTo(2027);

        ProtocolNumberHttp.createDeed(mockMvc, 1, ProtocolNumberHttp.createFolio(
                mockMvc, 3, 2027, "Nuevo", scope.typeId, scope.notaryId));
        MvcResult yearClash = ProtocolNumberHttp.putFolio(
                mockMvc, firstFolio, 1, 2027, "Utilizado", scope.typeId, scope.notaryId,
                ProtocolNumberHttp.folioDeedId(jdbc, firstFolio));
        assertThat(yearClash.getResponse().getStatus()).isEqualTo(409);
        assertThat(jdbc.queryForObject("SELECT year_number FROM folios WHERE id = ?", Integer.class, firstFolio))
                .isEqualTo(2026);

        int auxFolio = ProtocolNumberHttp.createFolio(mockMvc, 9, 2026, "Nuevo", auxType, scope.notaryId);
        ProtocolNumberHttp.startAuxiliary(mockMvc, auxFolio, "aux");
        MvcResult type = ProtocolNumberHttp.putFolio(
                mockMvc, firstFolio, 1, 2026, "Utilizado", auxType, scope.notaryId,
                ProtocolNumberHttp.folioDeedId(jdbc, firstFolio));
        assertThat(type.getResponse().getStatus()).isEqualTo(409);
        assertThat(jdbc.queryForObject("SELECT fk_id_folio_type FROM folios WHERE id = ?", Integer.class, firstFolio))
                .isEqualTo(scope.typeId);
    }

    @Test
    @DisplayName("changingAFolioTypeToTheOtherProtocolAnswers409AndChangesNothing")
    void changingAFolioTypeToTheOtherProtocolAnswers409AndChangesNothing() throws Exception {
        Scope scope = newScope(false);
        int auxType = ProtocolNumberHttp.createFolioType(mockMvc, "AuxMove " + System.nanoTime(), true);
        int principalFolio = folio(scope, 1);
        ProtocolNumberHttp.createDeed(mockMvc, 1, principalFolio);
        int auxFolio = ProtocolNumberHttp.createFolio(mockMvc, 9, 2026, "Nuevo", auxType, scope.notaryId);
        ProtocolNumberHttp.startAuxiliary(mockMvc, auxFolio, "aux");

        var type = ProtocolNumberHttp.json(ProtocolNumberHttp.getFolioType(mockMvc, scope.typeId));
        MvcResult refused = ProtocolNumberHttp.putFolioType(
                mockMvc, scope.typeId, type.path("name").asText(), true, type.path("version").asInt());

        assertThat(refused.getResponse().getStatus()).isEqualTo(409);
        assertThat(ProtocolNumberHttp.json(ProtocolNumberHttp.getFolioType(mockMvc, scope.typeId))
                .path("isAuxiliary").asBoolean()).isFalse();
        assertThat(jdbc.queryForObject(
                "SELECT is_auxiliary FROM folio_types WHERE id = ?", Boolean.class, scope.typeId)).isFalse();
    }

    @Test
    @DisplayName("theSameNumberIsAcceptedForAnotherNotaryYearOrProtocolAndAnUnchangedSave")
    void theSameNumberIsAcceptedForAnotherNotaryYearOrProtocolAndAnUnchangedSave() throws Exception {
        Scope scope = newScope(false);
        int otherNotary = ProtocolNumberHttp.createNotary(
                mockMvc, "2614o" + (System.nanoTime() % 100000), (int) (System.nanoTime() % 100000));
        int auxType = ProtocolNumberHttp.createFolioType(mockMvc, "AuxScope " + System.nanoTime(), true);
        int firstFolio = folio(scope, 1);
        int deed = ProtocolNumberHttp.createDeed(mockMvc, 1, firstFolio);

        MvcResult otherFolio = ProtocolNumberHttp.postFolio(
                mockMvc, 1, 2026, "Nuevo", scope.typeId, otherNotary, null);
        assertThat(otherFolio.getResponse().getStatus()).isEqualTo(201);
        MvcResult yearFolio = ProtocolNumberHttp.postFolio(
                mockMvc, 1, 2025, "Nuevo", scope.typeId, scope.notaryId, null);
        assertThat(yearFolio.getResponse().getStatus()).isEqualTo(201);
        MvcResult auxFolio = ProtocolNumberHttp.postFolio(
                mockMvc, 1, 2026, "Nuevo", auxType, scope.notaryId, null);
        assertThat(auxFolio.getResponse().getStatus()).isEqualTo(201);

        assertThat(ProtocolNumberHttp.postDeed(
                mockMvc, 1, ProtocolNumberHttp.json(otherFolio).get("idFolio").asInt(), null)
                .getResponse().getStatus()).isEqualTo(201);
        assertThat(ProtocolNumberHttp.postDeed(
                mockMvc, 1, ProtocolNumberHttp.json(yearFolio).get("idFolio").asInt(), null)
                .getResponse().getStatus()).isEqualTo(201);
        assertThat(ProtocolNumberHttp.startAuxiliary(
                mockMvc, ProtocolNumberHttp.json(auxFolio).get("idFolio").asInt(), "aux")
                .getResponse().getStatus()).isEqualTo(201);

        assertThat(ProtocolNumberHttp.putDeed(mockMvc, deed, 1, firstFolio).getResponse().getStatus()).isEqualTo(200);
        assertThat(ProtocolNumberHttp.putFolio(
                mockMvc, firstFolio, 1, 2026, "Utilizado", scope.typeId, scope.notaryId, deed)
                .getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("aDeedWithTwoFoliosKeepsItsNumber")
    void aDeedWithTwoFoliosKeepsItsNumber() throws Exception {
        Scope scope = newScope(false);
        int first = folio(scope, 1);
        int deed = ProtocolNumberHttp.createDeed(mockMvc, 1, first);
        int second = folio(scope, 2);
        jdbc.update("UPDATE folios SET fk_id_deed = ? WHERE id = ?", deed, second);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM folios WHERE fk_id_deed = ?", Integer.class, deed)).isEqualTo(2);
        assertThat(ProtocolNumberHttp.putDeed(mockMvc, deed, 1, first).getResponse().getStatus()).isIn(200, 400, 409);
        assertThat(jdbc.queryForObject("SELECT number FROM deeds WHERE id = ?", Integer.class, deed)).isEqualTo(1);
    }

    @Test
    @DisplayName("searchByARepeatedNumberReturnsEveryDeed")
    void searchByARepeatedNumberReturnsEveryDeed() throws Exception {
        Scope scope = newScope(false);
        int otherNotary = ProtocolNumberHttp.createNotary(
                mockMvc, "2614s" + (System.nanoTime() % 100000), (int) (System.nanoTime() % 100000));
        int number = 15_000 + (int) (System.nanoTime() % 10_000);
        assertThat(ProtocolNumberHttp.postDeed(mockMvc, number, folio(scope, 1), "search")
                .getResponse().getStatus()).isEqualTo(201);
        assertThat(ProtocolNumberHttp.postDeed(mockMvc, number, ProtocolNumberHttp.createFolio(
                mockMvc, 1, 2026, "Nuevo", scope.typeId, otherNotary), "search")
                .getResponse().getStatus()).isEqualTo(201);

        MvcResult search = ProtocolNumberHttp.searchDeeds(mockMvc, number);
        assertThat(search.getResponse().getStatus()).isEqualTo(200);
        assertThat(ProtocolNumberHttp.json(search).size()).isEqualTo(2);
    }

    @Test
    @DisplayName("editingADeedWithAMissingDateAnswers400AndLeavesTheDeedUnchanged")
    void editingADeedWithAMissingDateAnswers400AndLeavesTheDeedUnchanged() throws Exception {
        Scope scope = newScope(false);
        int folioId = folio(scope, 1);
        int deed = ProtocolNumberHttp.createDeed(mockMvc, 1, folioId);
        String beforeDate = jdbc.queryForObject("SELECT deed_date::text FROM deeds WHERE id = ?", String.class, deed);

        MvcResult refused = mockMvc.perform(put("/api/v1/deeds/" + deed)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"number": 1, "body": "Protocol deed 1", "status": "Sin Firmar", "idFolio": %d}
                                """.formatted(folioId)))
                .andReturn();

        assertThat(refused.getResponse().getStatus()).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT number FROM deeds WHERE id = ?", Integer.class, deed)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT deed_date::text FROM deeds WHERE id = ?", String.class, deed))
                .isEqualTo(beforeDate);
    }

    @Test
    @DisplayName("aGapWithoutAJustificationAnswers400AndWithOneTheDeedIsSaved")
    void aGapWithoutAJustificationAnswers400AndWithOneTheDeedIsSaved() throws Exception {
        Scope scope = newScope(false);
        ProtocolNumberHttp.createDeed(mockMvc, 1, folio(scope, 1));
        int gapFolio = folio(scope, 2);
        assertThat(ProtocolNumberHttp.postDeed(mockMvc, 5, gapFolio, null).getResponse().getStatus()).isEqualTo(400);
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, gapFolio)).isNull();
        assertThat(ProtocolNumberHttp.postDeed(mockMvc, 5, gapFolio, "justified skip").getResponse().getStatus())
                .isEqualTo(201);
    }

    private int folio(Scope scope, int number) throws Exception {
        return ProtocolNumberHttp.createFolio(mockMvc, number, 2026, "Nuevo", scope.typeId, scope.notaryId);
    }

    private Scope newScope(boolean auxiliary) throws Exception {
        long nonce = System.nanoTime() % 100000;
        int notary = ProtocolNumberHttp.createNotary(mockMvc, "2614d" + nonce, (int) nonce);
        int type = ProtocolNumberHttp.createFolioType(mockMvc, "Taken " + nonce, auxiliary);
        return new Scope(notary, type);
    }

    private record Scope(int notaryId, int typeId) {
    }
}
