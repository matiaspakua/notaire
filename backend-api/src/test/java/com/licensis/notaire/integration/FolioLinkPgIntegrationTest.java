package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.testing.ProtocolNumberHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * A folio of deed A is never given to deed B, a missing folio stores no deed,
 * and a linked folio stays in use. Issue #2614, scenarios 8, 9, 10 and 12.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Folio links on PostgreSQL (#2614)")
class FolioLinkPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Nuevo", "Utilizado", "Errose"})
    @DisplayName("creatingADeedOnATakenFolioAnswers409AndLeavesTheFolioAndBothDeeds")
    void creatingADeedOnATakenFolioAnswers409AndLeavesTheFolioAndBothDeeds(String status) throws Exception {
        Taken taken = takenFolio(status, false);
        int before = ProtocolNumberHttp.deedCount(jdbc);

        MvcResult refused = ProtocolNumberHttp.postDeed(mockMvc, 2, taken.folioId, "second");

        assertThat(refused.getResponse().getStatus()).isEqualTo(409);
        assertThat(ProtocolNumberHttp.deedCount(jdbc)).isEqualTo(before);
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, taken.folioId)).isEqualTo(taken.deedA);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Nuevo", "Utilizado", "Errose"})
    @DisplayName("editingAFolioOntoAnotherDeedAnswers409AndLeavesTheLink")
    void editingAFolioOntoAnotherDeedAnswers409AndLeavesTheLink(String status) throws Exception {
        Taken taken = takenFolio(status, false);
        int otherFolio = ProtocolNumberHttp.createFolio(
                mockMvc, 2, 2026, "Nuevo", taken.typeId, taken.notaryId);
        int deedB = ProtocolNumberHttp.createDeed(mockMvc, 2, otherFolio);

        MvcResult refused = ProtocolNumberHttp.putFolio(
                mockMvc, taken.folioId, 1, 2026, status, taken.typeId, taken.notaryId, deedB);

        assertThat(refused.getResponse().getStatus()).isEqualTo(409);
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, taken.folioId)).isEqualTo(taken.deedA);
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, otherFolio)).isEqualTo(deedB);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Nuevo", "Utilizado", "Errose"})
    @DisplayName("startingAnAuxiliaryDeedOnATakenFolioAnswers409")
    void startingAnAuxiliaryDeedOnATakenFolioAnswers409(String status) throws Exception {
        Taken taken = takenFolio(status, true);
        int before = ProtocolNumberHttp.deedCount(jdbc);

        MvcResult refused = ProtocolNumberHttp.startAuxiliary(mockMvc, taken.folioId, "again");

        assertThat(refused.getResponse().getStatus()).isEqualTo(409);
        assertThat(ProtocolNumberHttp.deedCount(jdbc)).isEqualTo(before);
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, taken.folioId)).isEqualTo(taken.deedA);
    }

    @Test
    @DisplayName("creatingADeedWithAFolioThatDoesNotExistStoresNoDeed")
    void creatingADeedWithAFolioThatDoesNotExistStoresNoDeed() throws Exception {
        int before = ProtocolNumberHttp.deedCount(jdbc);
        MvcResult refused = ProtocolNumberHttp.postDeed(mockMvc, 1, 9_999_991, null);
        assertThat(refused.getResponse().getStatus()).isIn(400, 404, 409);
        assertThat(ProtocolNumberHttp.deedCount(jdbc)).isEqualTo(before);
    }

    @Test
    @DisplayName("aLinkThatFailsAfterTheDeedIsWrittenStoresNoDeed")
    void aLinkThatFailsAfterTheDeedIsWrittenStoresNoDeed() throws Exception {
        Scope scope = newScope(false);
        int folio = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        jdbc.update("UPDATE folios SET fk_id_deed = NULL WHERE id = ?", folio);
        int before = ProtocolNumberHttp.deedCount(jdbc);
        jdbc.execute("ALTER TABLE folios ADD CONSTRAINT folio_link_must_fail CHECK (id <> "
                + folio + " OR fk_id_deed IS NULL)");
        try {
            MvcResult refused = ProtocolNumberHttp.postDeed(mockMvc, 1, folio, null);
            assertThat(refused.getResponse().getStatus()).isIn(400, 409, 500);
            assertThat(refused.getResponse().getStatus()).isNotEqualTo(201);
            assertThat(ProtocolNumberHttp.deedCount(jdbc)).isEqualTo(before);
            assertThat(ProtocolNumberHttp.folioDeedId(jdbc, folio)).isNull();
        } finally {
            jdbc.execute("ALTER TABLE folios DROP CONSTRAINT IF EXISTS folio_link_must_fail");
        }
    }

    @Test
    @DisplayName("aLinkedFolioPutInANotebookStillReportsInUseAndCannotBeDeleted")
    void aLinkedFolioPutInANotebookStillReportsInUseAndCannotBeDeleted() throws Exception {
        Taken taken = takenFolio("Nuevo", false);
        jdbc.update("UPDATE folios SET status = 'Asignado' WHERE id = ?", taken.folioId);

        MvcResult inUse = ProtocolNumberHttp.folioInUse(mockMvc, taken.folioId);
        assertThat(inUse.getResponse().getStatus()).isEqualTo(200);
        assertThat(ProtocolNumberHttp.json(inUse).get("inUse").asBoolean()).isTrue();

        MvcResult deleted = ProtocolNumberHttp.deleteFolio(mockMvc, taken.folioId);
        assertThat(deleted.getResponse().getStatus()).isEqualTo(409);
        assertThat(ProtocolNumberHttp.folioExists(jdbc, taken.folioId)).isTrue();
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, taken.folioId)).isEqualTo(taken.deedA);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Nuevo", "Errose", "Asignado"})
    @DisplayName("anOldFolioFormWithoutTheDeedAnswers409AndTheLinkStays")
    void anOldFolioFormWithoutTheDeedAnswers409AndTheLinkStays(String status) throws Exception {
        Taken taken = takenFolio(status, false);
        jdbc.update("UPDATE folios SET status = ? WHERE id = ?", status, taken.folioId);

        MvcResult refused = ProtocolNumberHttp.putFolio(
                mockMvc, taken.folioId, 1, 2026, status, taken.typeId, taken.notaryId, null);

        assertThat(refused.getResponse().getStatus()).isEqualTo(409);
        assertThat(ProtocolNumberHttp.folioDeedId(jdbc, taken.folioId)).isEqualTo(taken.deedA);
    }

    private Taken takenFolio(String status, boolean auxiliary) throws Exception {
        Scope scope = newScope(auxiliary);
        int folio = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int deed;
        if (auxiliary) {
            MvcResult started = ProtocolNumberHttp.startAuxiliary(mockMvc, folio, "aux body");
            assertThat(started.getResponse().getStatus()).isEqualTo(201);
            deed = ProtocolNumberHttp.json(started).get("idDeed").asInt();
        } else {
            deed = ProtocolNumberHttp.createDeed(mockMvc, 1, folio);
        }
        jdbc.update("UPDATE folios SET status = ? WHERE id = ?", status, folio);
        return new Taken(scope.notaryId, scope.typeId, folio, deed);
    }

    private Scope newScope(boolean auxiliary) throws Exception {
        long nonce = System.nanoTime() % 100000;
        int notary = ProtocolNumberHttp.createNotary(mockMvc, "2614l" + nonce, (int) nonce);
        int type = ProtocolNumberHttp.createFolioType(mockMvc, "Link " + nonce, auxiliary);
        return new Scope(notary, type);
    }

    private record Scope(int notaryId, int typeId) {
    }

    private record Taken(int notaryId, int typeId, int folioId, int deedA) {
    }
}
