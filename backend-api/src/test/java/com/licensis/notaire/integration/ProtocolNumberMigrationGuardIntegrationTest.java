package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * V56 stops on existing duplicates, applies on clean data, and R56 removes the
 * rules. The read-only check lists the same rows. Issue #2614, scenarios 15 to 17.
 */
@Testcontainers(disabledWithoutDocker = true)
@Tag("pg-integration")
@DisplayName("V56 protocol number migration guard (#2614)")
class ProtocolNumberMigrationGuardIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    private static final PostgreSQLContainer<?> POSTGRESQL_CONTAINER =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("notaire_protocol_guard")
                    .withUsername("admin")
                    .withPassword("admin");

    private static final Map<String, String> FLYWAY_PLACEHOLDERS = Map.of(
            "exporterUsername", "test_exporter",
            "exporterPassword", "test_exporter_password");

    @BeforeEach
    void emptyDatabase() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA public CASCADE");
            statement.execute("CREATE SCHEMA public");
        }
    }

    @Test
    @DisplayName("v56StopsOnExistingDuplicatesAndLeavesSchemaAndRowsAsBefore")
    void v56StopsOnExistingDuplicatesAndLeavesSchemaAndRowsAsBefore() throws Exception {
        migrateTo("55");
        List<String> expected = seedDuplicates();
        String schemaBefore = schemaSnapshot();
        String rowsBefore = rowSnapshot();

        Flyway latest = flyway(null);
        assertThatThrownBy(latest::migrate)
                .isInstanceOf(FlywayException.class)
                .hasMessageContaining("V56 aborted")
                .satisfies(error -> {
                    for (String row : expected) {
                        assertThat(error.getMessage()).contains(row);
                    }
                });
        assertThat(schemaSnapshot()).isEqualTo(schemaBefore);
        assertThat(rowSnapshot()).isEqualTo(rowsBefore);
    }

    @Test
    @DisplayName("v56AppliesOnCleanDataAndR56RemovesTheRulesKeepingEveryRow")
    void v56AppliesOnCleanDataAndR56RemovesTheRulesKeepingEveryRow() throws Exception {
        migrateTo("55");
        seedClean();
        String rowsBefore = rowSnapshot();

        flyway(null).migrate();
        assertThat(rowSnapshot()).isEqualTo(rowsBefore);
        assertThat(indexExists("uq_folios_protocol_number")).isTrue();

        runRollback();
        assertThat(rowSnapshot()).isEqualTo(rowsBefore);
        assertThat(indexExists("uq_folios_protocol_number")).isFalse();
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.execute(
                    """
                    INSERT INTO folios (version, number, year_number, status, fk_id_folio_type, fk_id_notary_person)
                    SELECT 0, number, year_number, 'Nuevo', fk_id_folio_type, fk_id_notary_person
                    FROM folios ORDER BY id LIMIT 1
                    """);
        }
    }

    @Test
    @DisplayName("theCheckBeforeTheUpgradeListsTheSameRowsAsTheMigrationAndChangesNothing")
    void theCheckBeforeTheUpgradeListsTheSameRowsAsTheMigrationAndChangesNothing() throws Exception {
        migrateTo("55");
        seedDuplicates();
        String rowsBefore = rowSnapshot();
        Path script = checkScript();
        assertThat(script).exists();
        String sql = Files.readString(script);
        assertThat(sql).containsIgnoringCase("BEGIN READ ONLY");

        Set<String> listed = new LinkedHashSet<>();
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            boolean hasResult = statement.execute(sql);
            while (true) {
                if (hasResult) {
                    try (ResultSet rs = statement.getResultSet()) {
                        while (rs.next()) {
                            String line = rs.getString(1);
                            if (line != null && !line.isBlank()) {
                                listed.add(line);
                            }
                        }
                    }
                } else if (statement.getUpdateCount() == -1) {
                    break;
                }
                hasResult = statement.getMoreResults();
            }
        }
        assertThat(rowSnapshot()).isEqualTo(rowsBefore);

        Flyway latest = flyway(null);
        assertThatThrownBy(latest::migrate)
                .isInstanceOf(FlywayException.class)
                .satisfies(error -> {
                    Set<String> fromMessage = listingOf(error.getMessage());
                    assertThat(listed).containsExactlyInAnyOrderElementsOf(fromMessage);
                    assertThat(fromMessage).containsExactlyInAnyOrderElementsOf(listed);
                });
    }

    private static Set<String> listingOf(String message) {
        Set<String> rows = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile("(folio|deed) \\d+ (?:number|folio) \\d+ notary \\d+ year \\d+ (?:principal|auxiliary)")
                .matcher(message == null ? "" : message);
        while (matcher.find()) {
            rows.add(matcher.group());
        }
        return rows;
    }

    private void migrateTo(String version) {
        flyway(version).migrate();
    }

    private Flyway flyway(String target) {
        var config = Flyway.configure()
                .dataSource(POSTGRESQL_CONTAINER.getJdbcUrl(), POSTGRESQL_CONTAINER.getUsername(),
                        POSTGRESQL_CONTAINER.getPassword())
                .locations("classpath:db/migration")
                .placeholders(FLYWAY_PLACEHOLDERS);
        if (target != null) {
            config.target(target);
        }
        return config.load();
    }

    private List<String> seedDuplicates() throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            int notary = insertNotary(statement, "dup-notary-" + System.nanoTime());
            int type = insertType(statement, "Dup principal", false);
            int folioA = insertFolio(statement, 1, 2026, type, notary, null);
            int folioB = insertFolio(statement, 1, 2026, type, notary, null);
            int folioC = insertFolio(statement, 1, 2026, type, notary, null);
            rows.add("folio");
            rows.add(String.valueOf(folioA));
            rows.add(String.valueOf(folioB));
            rows.add(String.valueOf(folioC));
            int deedA = insertDeed(statement, 7);
            int deedB = insertDeed(statement, 7);
            int linkedA = insertFolio(statement, 10, 2026, type, notary, deedA);
            int linkedB = insertFolio(statement, 11, 2026, type, notary, deedB);
            rows.add("deed");
            rows.add(String.valueOf(linkedA));
            rows.add(String.valueOf(linkedB));
            int folioD = insertFolio(statement, 20, 2025, type, notary, null);
            int folioE = insertFolio(statement, 20, 2025, type, notary, null);
            rows.add(String.valueOf(folioD));
            rows.add(String.valueOf(folioE));
            int deedC = insertDeed(statement, 9);
            int deedD = insertDeed(statement, 9);
            rows.add(String.valueOf(insertFolio(statement, 30, 2025, type, notary, deedC)));
            rows.add(String.valueOf(insertFolio(statement, 31, 2025, type, notary, deedD)));
        }
        return rows;
    }

    private void seedClean() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            int notary = insertNotary(statement, "clean-notary-" + System.nanoTime());
            int type = insertType(statement, "Clean principal", false);
            int deed = insertDeed(statement, 1);
            insertFolio(statement, 1, 2026, type, notary, deed);
            insertFolio(statement, 2, 2026, type, notary, deed);
            insertFolio(statement, 3, 2026, type, notary, null);
        }
    }

    private int insertNotary(Statement statement, String identification) throws SQLException {
        try (ResultSet rs = statement.executeQuery(
                """
                INSERT INTO people (version, first_name, last_name, identification_number, is_client,
                                    fk_id_identification_type, notary_registration_number)
                VALUES (0, 'N', 'Guard', '%s', false, 1, 8001) RETURNING id
                """.formatted(identification))) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private int insertType(Statement statement, String name, boolean auxiliary) throws SQLException {
        try (ResultSet rs = statement.executeQuery(
                """
                INSERT INTO folio_types (version, name, enabled, is_auxiliary)
                VALUES (0, '%s', true, %s) RETURNING id
                """.formatted(name, auxiliary))) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private int insertDeed(Statement statement, int number) throws SQLException {
        try (ResultSet rs = statement.executeQuery(
                """
                INSERT INTO deeds (version, number, deed_date, body, status)
                VALUES (0, %d, DATE '2026-06-01', 'guard', 'Sin Firmar') RETURNING id
                """.formatted(number))) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private int insertFolio(Statement statement, int number, int year, int type, int notary, Integer deed)
            throws SQLException {
        String deedSql = deed == null ? "NULL" : deed.toString();
        try (ResultSet rs = statement.executeQuery(
                """
                INSERT INTO folios (version, number, year_number, status, fk_id_folio_type, fk_id_notary_person, fk_id_deed)
                VALUES (0, %d, %d, 'Nuevo', %d, %d, %s) RETURNING id
                """.formatted(number, year, type, notary, deedSql))) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private String schemaSnapshot() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(
                        """
                        SELECT table_name || '.' || column_name FROM information_schema.columns
                        WHERE table_schema = 'public' ORDER BY 1
                        """)) {
            StringBuilder out = new StringBuilder();
            while (rs.next()) {
                out.append(rs.getString(1)).append('\n');
            }
            return out.toString();
        }
    }

    private String rowSnapshot() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(
                        """
                        SELECT 'folio ' || id || ' ' || number || ' ' || year_number || ' ' ||
                               COALESCE(fk_id_deed::text, '-') FROM folios ORDER BY id
                        """)) {
            StringBuilder out = new StringBuilder();
            while (rs.next()) {
                out.append(rs.getString(1)).append('\n');
            }
            return out.toString();
        }
    }

    private boolean indexExists(String name) throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(
                        "SELECT COUNT(*) FROM pg_indexes WHERE indexname = '" + name + "'")) {
            rs.next();
            return rs.getInt(1) == 1;
        }
    }

    private void runRollback() throws Exception {
        Path script = Path.of("src/main/resources/db/migration/R56__protocol_number_rules.sql");
        if (!Files.exists(script)) {
            script = Path.of("backend-api/src/main/resources/db/migration/R56__protocol_number_rules.sql");
        }
        String sql = Files.readString(script);
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private Path checkScript() {
        Path direct = Path.of("tools/check-protocol-numbers.sql");
        if (Files.exists(direct) || Files.exists(Path.of("src/main/resources/db/migration"))) {
            return direct;
        }
        return Path.of("backend-api/tools/check-protocol-numbers.sql");
    }

    private Connection connection() throws SQLException {
        return DriverManager.getConnection(
                POSTGRESQL_CONTAINER.getJdbcUrl(),
                POSTGRESQL_CONTAINER.getUsername(),
                POSTGRESQL_CONTAINER.getPassword());
    }
}
