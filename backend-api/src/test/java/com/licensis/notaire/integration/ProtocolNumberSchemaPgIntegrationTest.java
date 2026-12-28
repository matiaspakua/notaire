package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.licensis.notaire.testing.ProtocolNumberHttp;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * The database refuses a repeated deed or folio number. Issue #2614, scenario 3
 * and invariants 1 to 3.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Protocol number schema on PostgreSQL (#2614)")
class ProtocolNumberSchemaPgIntegrationTest extends BaseIntegrationTest {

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
    @DisplayName("directSqlRefusesADuplicateFolioNumberAndADuplicateDeedNumber")
    void directSqlRefusesADuplicateFolioNumberAndADuplicateDeedNumber() throws Exception {
        Scope scope = newScope();
        int folio = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        ProtocolNumberHttp.createDeed(mockMvc, 1, folio);

        assertThatThrownBy(() -> jdbc.update(
                """
                INSERT INTO folios (version, number, year_number, status, fk_id_folio_type, fk_id_notary_person)
                VALUES (0, 1, 2026, 'Nuevo', ?, ?)
                """,
                scope.typeId, scope.notaryId))
                .isInstanceOf(DataIntegrityViolationException.class);

        int other = ProtocolNumberHttp.createFolio(mockMvc, 2, 2026, "Nuevo", scope.typeId, scope.notaryId);
        Integer secondDeed = jdbc.queryForObject(
                """
                INSERT INTO deeds (version, number, deed_date, body, status)
                VALUES (0, 1, DATE '2026-06-01', 'dup', 'Sin Firmar') RETURNING id
                """,
                Integer.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE folios SET fk_id_deed = ? WHERE id = ?", secondDeed, other))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("editingADeedNumberOrAFolioTypeFlagIsJudgedByTheDatabase")
    void editingADeedNumberOrAFolioTypeFlagIsJudgedByTheDatabase() throws Exception {
        Scope scope = newScope();
        int first = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int second = ProtocolNumberHttp.createFolio(mockMvc, 2, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int deedA = ProtocolNumberHttp.createDeed(mockMvc, 1, first);
        int deedB = ProtocolNumberHttp.createDeed(mockMvc, 2, second);

        assertThatThrownBy(() -> jdbc.update("UPDATE deeds SET number = 1 WHERE id = ?", deedB))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT number FROM deeds WHERE id = ?", Integer.class, deedB)).isEqualTo(2);
        assertThat(deedA).isPositive();

        int auxType = ProtocolNumberHttp.createFolioType(mockMvc, "SchemaAux " + System.nanoTime(), true);
        int auxFolio = ProtocolNumberHttp.createFolio(mockMvc, 2, 2026, "Nuevo", auxType, scope.notaryId);
        ProtocolNumberHttp.startAuxiliary(mockMvc, auxFolio, "aux");
        assertThatThrownBy(() -> jdbc.update("UPDATE folio_types SET is_auxiliary = true WHERE id = ?", scope.typeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("theTriggerFunctionKeepsAFixedSearchPathAndTheCallerRights")
    void theTriggerFunctionKeepsAFixedSearchPathAndTheCallerRights() {
        List<String> settings = jdbc.query(
                """
                SELECT unnest(p.proconfig) FROM pg_proc p
                JOIN pg_namespace n ON n.oid = p.pronamespace
                WHERE n.nspname = 'public' AND p.proname LIKE '%protocol%number%'
                """,
                (rs, row) -> rs.getString(1));
        assertThat(settings).anyMatch(value -> value != null && value.startsWith("search_path="));
        Boolean securityDefiner = jdbc.queryForObject(
                """
                SELECT bool_or(p.prosecdef) FROM pg_proc p
                JOIN pg_namespace n ON n.oid = p.pronamespace
                WHERE n.nspname = 'public' AND p.proname LIKE '%protocol%number%'
                """,
                Boolean.class);
        assertThat(securityDefiner).isFalse();
    }

    @Test
    @DisplayName("generatedWritesNeverBreakTheThreeProtocolInvariants")
    void generatedWritesNeverBreakTheThreeProtocolInvariants() throws Exception {
        Scope scope = newScope();
        Random random = new Random(2614);
        List<Integer> folios = new ArrayList<>();
        List<Integer> deeds = new ArrayList<>();
        for (int step = 0; step < 24; step++) {
            int choice = random.nextInt(4);
            try {
                if (choice == 0 || folios.isEmpty()) {
                    int number = 1 + random.nextInt(6);
                    folios.add(ProtocolNumberHttp.createFolio(
                            mockMvc, number, 2026, "Nuevo", scope.typeId, scope.notaryId));
                } else if (choice == 1) {
                    int folio = folios.get(random.nextInt(folios.size()));
                    int number = 1 + random.nextInt(6);
                    deeds.add(ProtocolNumberHttp.createDeed(mockMvc, number, folio));
                } else if (choice == 2 && !deeds.isEmpty()) {
                    int deed = deeds.get(random.nextInt(deeds.size()));
                    jdbc.update("UPDATE deeds SET number = ? WHERE id = ?", 1 + random.nextInt(6), deed);
                } else {
                    jdbc.update("UPDATE folio_types SET is_auxiliary = NOT is_auxiliary WHERE id = ?", scope.typeId);
                }
            } catch (Exception ignored) {
                // A refused write is a legal step; the invariants are checked on the rows that remain.
            }
            assertInvariantsHold();
        }
    }

    private void assertInvariantsHold() {
        Integer duplicateFolios = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM (
                  SELECT f.fk_id_notary_person, f.year_number, t.is_auxiliary, f.number
                  FROM folios f JOIN folio_types t ON t.id = f.fk_id_folio_type
                  GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1
                ) d
                """,
                Integer.class);
        Integer duplicateDeeds = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM (
                  SELECT f.fk_id_notary_person, f.year_number, t.is_auxiliary, d.number
                  FROM folios f
                  JOIN folio_types t ON t.id = f.fk_id_folio_type
                  JOIN deeds d ON d.id = f.fk_id_deed
                  GROUP BY 1, 2, 3, 4 HAVING COUNT(DISTINCT d.id) > 1
                ) d
                """,
                Integer.class);
        assertThat(duplicateFolios).isZero();
        assertThat(duplicateDeeds).isZero();
        Integer copied = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_name = 'folios' AND column_name IN ('deed_number', 'is_auxiliary')
                """,
                Integer.class);
        assertThat(copied).isEqualTo(2);
        Integer mismatched = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM folios f
                JOIN folio_types t ON t.id = f.fk_id_folio_type
                LEFT JOIN deeds d ON d.id = f.fk_id_deed
                WHERE f.deed_number IS DISTINCT FROM d.number
                   OR f.is_auxiliary IS DISTINCT FROM t.is_auxiliary
                """,
                Integer.class);
        assertThat(mismatched).isZero();
    }

    private Scope newScope() throws Exception {
        long nonce = System.nanoTime() % 100000;
        int notary = ProtocolNumberHttp.createNotary(mockMvc, "2614h" + nonce, (int) nonce);
        int type = ProtocolNumberHttp.createFolioType(mockMvc, "Schema " + nonce, false);
        return new Scope(notary, type);
    }

    private record Scope(int notaryId, int typeId) {
    }
}
