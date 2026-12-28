package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.testing.ProtocolNumberHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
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
 * Auxiliary numbers are given back after a failure, and each notary has its own
 * sequence. Issue #2614, scenario 14.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Auxiliary deed numbers on PostgreSQL (#2614)")
class AuxiliaryNumberPgIntegrationTest extends BaseIntegrationTest {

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
    @DisplayName("aFailedAuxiliaryStartGivesItsNumberToTheNextDeed")
    void aFailedAuxiliaryStartGivesItsNumberToTheNextDeed() throws Exception {
        Scope scope = newScope();
        int first = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        MvcResult started = ProtocolNumberHttp.startAuxiliary(mockMvc, first, "first");
        assertThat(started.getResponse().getStatus()).isEqualTo(201);
        int firstNumber = ProtocolNumberHttp.json(started).get("number").asInt();

        int failing = ProtocolNumberHttp.createFolio(mockMvc, 2, 2026, "Nuevo", scope.typeId, scope.notaryId);
        jdbc.execute("ALTER TABLE folios ADD CONSTRAINT aux_link_must_fail CHECK (fk_id_deed IS NULL OR number <> 2)");
        try {
            MvcResult failed = ProtocolNumberHttp.startAuxiliary(mockMvc, failing, "fail");
            assertThat(failed.getResponse().getStatus()).isNotEqualTo(201);
        } finally {
            jdbc.execute("ALTER TABLE folios DROP CONSTRAINT IF EXISTS aux_link_must_fail");
        }

        int nextFolio = ProtocolNumberHttp.createFolio(mockMvc, 3, 2026, "Nuevo", scope.typeId, scope.notaryId);
        MvcResult next = ProtocolNumberHttp.startAuxiliary(mockMvc, nextFolio, "next");
        assertThat(next.getResponse().getStatus()).isEqualTo(201);
        assertThat(ProtocolNumberHttp.json(next).get("number").asInt()).isEqualTo(firstNumber + 1);
    }

    @Test
    @DisplayName("twoNotariesKeepSeparateAuxiliarySequences")
    void twoNotariesKeepSeparateAuxiliarySequences() throws Exception {
        Scope left = newScope();
        Scope right = newScope();
        MvcResult leftStart = ProtocolNumberHttp.startAuxiliary(
                mockMvc,
                ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", left.typeId, left.notaryId),
                "left");
        MvcResult rightStart = ProtocolNumberHttp.startAuxiliary(
                mockMvc,
                ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", right.typeId, right.notaryId),
                "right");
        assertThat(leftStart.getResponse().getStatus()).isEqualTo(201);
        assertThat(rightStart.getResponse().getStatus()).isEqualTo(201);
        assertThat(ProtocolNumberHttp.json(leftStart).get("number").asInt()).isEqualTo(1);
        assertThat(ProtocolNumberHttp.json(rightStart).get("number").asInt()).isEqualTo(1);
    }

    private Scope newScope() throws Exception {
        long nonce = System.nanoTime() % 100000;
        int notary = ProtocolNumberHttp.createNotary(mockMvc, "2614a" + nonce, (int) nonce);
        int type = ProtocolNumberHttp.createFolioType(mockMvc, "AuxNum " + nonce, true);
        return new Scope(notary, type);
    }

    private record Scope(int notaryId, int typeId) {
    }
}
