package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.licensis.notaire.testing.ProtocolNumberHttp;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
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
 * Each refusal names the rule and the number, and logs only numbering data.
 * Issue #2614, scenario 18.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Protocol number refusals on PostgreSQL (#2614)")
class ProtocolNumberRefusalPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;
    private ListAppender<ILoggingEvent> appender;
    private Logger root;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        appender = new ListAppender<>();
        appender.start();
        root.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        root.detachAppender(appender);
    }

    @Test
    @DisplayName("eachRuleNamesTheTakenNumberAndLogsTheFiveNumberingFields")
    void eachRuleNamesTheTakenNumberAndLogsTheFiveNumberingFields() throws Exception {
        Scope scope = newScope();
        String marker = "SecretBody" + System.nanoTime();
        int first = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        ProtocolNumberHttp.createDeed(mockMvc, 1, first);
        ProtocolNumberHttp.createDeed(mockMvc, 2, ProtocolNumberHttp.createFolio(
                mockMvc, 4, 2026, "Nuevo", scope.typeId, scope.notaryId));
        ProtocolNumberHttp.createDeed(mockMvc, 3, ProtocolNumberHttp.createFolio(
                mockMvc, 5, 2026, "Nuevo", scope.typeId, scope.notaryId));
        ProtocolNumberHttp.createDeed(mockMvc, 4, ProtocolNumberHttp.createFolio(
                mockMvc, 6, 2026, "Nuevo", scope.typeId, scope.notaryId));
        int second = ProtocolNumberHttp.createFolio(mockMvc, 2, 2026, "Nuevo", scope.typeId, scope.notaryId);

        appender.list.clear();
        assertRefusal(ProtocolNumberHttp.postDeed(mockMvc, 4, second, marker), "DEED_NUMBER_TAKEN", 4, scope, marker);

        appender.list.clear();
        assertRefusal(
                ProtocolNumberHttp.postFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId, null),
                "FOLIO_NUMBER_TAKEN", 1, scope, marker);

        int free = ProtocolNumberHttp.createFolio(mockMvc, 3, 2026, "Nuevo", scope.typeId, scope.notaryId);
        appender.list.clear();
        assertRefusal(ProtocolNumberHttp.postDeed(mockMvc, 8, first, marker), "FOLIO_TAKEN", 1, scope, marker);

        appender.list.clear();
        assertRefusal(ProtocolNumberHttp.deleteFolio(mockMvc, first), "FOLIO_IN_USE", 1, scope, marker);
        assertThat(free).isPositive();
    }

    @Test
    @DisplayName("aRefusalForcedThroughTheConstraintAloneGivesTheSameBody")
    void aRefusalForcedThroughTheConstraintAloneGivesTheSameBody() throws Exception {
        Scope scope = newScope();
        ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int moving = ProtocolNumberHttp.createFolio(mockMvc, 9, 2026, "Nuevo", scope.typeId, scope.notaryId);

        try (Connection holder = connection(); Connection watcher = connection()) {
            holder.setAutoCommit(false);
            try (Statement statement = holder.createStatement()) {
                statement.executeUpdate("UPDATE folios SET number = 2 WHERE id = " + moving);
            }

            ExecutorService pool = Executors.newSingleThreadExecutor();
            try {
                Future<MvcResult> pending = pool.submit(() -> ProtocolNumberHttp.postFolio(
                        mockMvc, 2, 2026, "Nuevo", scope.typeId, scope.notaryId, null));
                waitUntilBlocked(watcher);
                holder.commit();
                MvcResult refused = pending.get(10, TimeUnit.SECONDS);
                JsonNode body = ProtocolNumberHttp.json(refused);
                assertThat(refused.getResponse().getStatus()).isEqualTo(409);
                assertThat(body.path("details").path("rule").asText()).isEqualTo("FOLIO_NUMBER_TAKEN");
                assertThat(body.path("details").path("number").asInt()).isEqualTo(2);
                assertThat(body.path("details").path("notaryId").asInt()).isEqualTo(scope.notaryId);
                assertThat(body.path("details").path("year").asInt()).isEqualTo(2026);
                assertThat(body.path("details").path("number").asInt()).isNotEqualTo(0);
            } finally {
                pool.shutdownNow();
                holder.rollback();
            }
        }
    }

    @Test
    @DisplayName("aDeedEditForcedThroughTheConstraintAloneNamesTheNumberNotaryAndYear")
    void aDeedEditForcedThroughTheConstraintAloneNamesTheNumberNotaryAndYear() throws Exception {
        Scope scope = newScope();
        int firstFolio = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int secondFolio = ProtocolNumberHttp.createFolio(mockMvc, 2, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int thirdFolio = ProtocolNumberHttp.createFolio(mockMvc, 3, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int first = ProtocolNumberHttp.createDeed(mockMvc, 1, firstFolio);
        int second = ProtocolNumberHttp.createDeed(mockMvc, 2, secondFolio);
        ProtocolNumberHttp.createDeed(mockMvc, 3, thirdFolio);

        try (Connection holder = connection(); Connection watcher = connection()) {
            holder.setAutoCommit(false);
            try (Statement statement = holder.createStatement()) {
                statement.executeUpdate("UPDATE deeds SET number = 4 WHERE id = " + first);
            }

            ExecutorService pool = Executors.newSingleThreadExecutor();
            try {
                Future<MvcResult> pending = pool.submit(
                        () -> ProtocolNumberHttp.putDeed(mockMvc, second, 4, secondFolio));
                waitUntilBlocked(watcher);
                holder.commit();
                MvcResult refused = pending.get(10, TimeUnit.SECONDS);
                JsonNode body = ProtocolNumberHttp.json(refused);
                assertThat(refused.getResponse().getStatus()).isEqualTo(409);
                assertThat(body.path("details").path("rule").asText()).isEqualTo("DEED_NUMBER_TAKEN");
                assertThat(body.path("details").path("number").asInt()).isEqualTo(4);
                assertThat(body.path("details").path("notaryId").asInt()).isEqualTo(scope.notaryId);
                assertThat(body.path("details").path("year").asInt()).isEqualTo(2026);
                assertThat(jdbc.queryForObject("SELECT number FROM deeds WHERE id = ?", Integer.class, second))
                        .isEqualTo(2);
            } finally {
                pool.shutdownNow();
                holder.rollback();
            }
        }
    }

    private void assertRefusal(MvcResult result, String rule, int number, Scope scope, String marker)
            throws Exception {
        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        JsonNode body = ProtocolNumberHttp.json(result);
        assertThat(body.path("details").path("rule").asText()).isEqualTo(rule);
        assertThat(body.path("details").path("number").asInt()).isEqualTo(number);
        assertThat(body.path("details").path("notaryId").asInt()).isEqualTo(scope.notaryId);
        assertThat(body.path("details").path("year").asInt()).isEqualTo(2026);
        assertThat(body.path("details").path("protocol").asText()).isIn("principal", "auxiliary", "PRINCIPAL", "AUXILIARY");
        List<String> lines = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
        List<String> refusal = lines.stream().filter(line -> line.contains(rule)).toList();
        assertThat(refusal).as("one log line for %s", rule).hasSize(1);
        assertThat(refusal.get(0))
                .contains(rule)
                .contains(String.valueOf(number))
                .contains(String.valueOf(scope.notaryId))
                .contains("2026");
        String joined = String.join("\n", lines);
        assertThat(joined).doesNotContain(marker);
        assertThat(joined).doesNotContain("Protocol");
        assertThat(joined).doesNotContain("Notary");
    }

    private void waitUntilBlocked(Connection watcher) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            try (Statement statement = watcher.createStatement();
                    ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM pg_locks WHERE NOT granted")) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    return;
                }
            }
            Thread.sleep(20);
        }
        throw new AssertionError("the request did not wait on a lock");
    }

    private Connection connection() throws SQLException {
        return DriverManager.getConnection(
                POSTGRESQL_CONTAINER.getJdbcUrl(),
                POSTGRESQL_CONTAINER.getUsername(),
                POSTGRESQL_CONTAINER.getPassword());
    }

    private Scope newScope() throws Exception {
        long nonce = System.nanoTime() % 100000;
        int notary = ProtocolNumberHttp.createNotary(mockMvc, "2614r" + nonce, (int) nonce);
        int type = ProtocolNumberHttp.createFolioType(mockMvc, "Refuse " + nonce, false);
        return new Scope(notary, type);
    }

    private record Scope(int notaryId, int typeId) {
    }
}
