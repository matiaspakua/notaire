package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.testing.ProtocolNumberHttp;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Concurrent protocol-number writes, PostgreSQL only. Issue #2614, scenarios 1, 4, 7, 11 and 13.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Protocol numbers at once on PostgreSQL (#2614)")
class ProtocolNumberConcurrencyPgIntegrationTest extends BaseIntegrationTest {

    @DynamicPropertySource
    static void poolForConcurrentWrites(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "24");
    }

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
    @DisplayName("twentyEqualDeedNumbersAtOnceSaveOneAndRefuseNineteenWith409")
    void twentyEqualDeedNumbersAtOnceSaveOneAndRefuseNineteenWith409() throws Exception {
        Scope scope = newScope(false);
        List<Integer> folios = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            folios.add(ProtocolNumberHttp.createFolio(mockMvc, 100 + i, 2026, "Nuevo", scope.typeId, scope.notaryId));
        }

        List<Integer> statuses = runTogether(20, index -> ProtocolNumberHttp.postDeed(
                mockMvc, 1, folios.get(index), null).getResponse().getStatus());

        assertThat(statuses.stream().filter(status -> status == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(status -> status == 409).count()).isEqualTo(19);
        assertThat(statuses).doesNotContain(500);
        assertThat(jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM deeds d
                JOIN folios f ON f.fk_id_deed = d.id
                WHERE d.number = 1 AND f.fk_id_notary_person = ?
                """,
                Integer.class, scope.notaryId)).isEqualTo(1);
    }

    @Test
    @DisplayName("twentyEqualFolioNumbersAtOnceSaveOneAndRefuseNineteenWith409")
    void twentyEqualFolioNumbersAtOnceSaveOneAndRefuseNineteenWith409() throws Exception {
        Scope scope = newScope(false);

        List<Integer> statuses = runTogether(20, () -> ProtocolNumberHttp.postFolio(
                mockMvc, 44, 2026, "Nuevo", scope.typeId, scope.notaryId, null).getResponse().getStatus());

        assertThat(statuses.stream().filter(status -> status == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(status -> status == 409).count()).isEqualTo(19);
        Integer stored = jdbc.queryForObject(
                "SELECT COUNT(*) FROM folios WHERE number = 44 AND year_number = 2026 AND fk_id_notary_person = ?",
                Integer.class, scope.notaryId);
        assertThat(stored).isEqualTo(1);
    }

    @Test
    @DisplayName("twoDeedsAskingForOneFreeFolioAtOnceLeaveExactlyOneDeed")
    void twoDeedsAskingForOneFreeFolioAtOnceLeaveExactlyOneDeed() throws Exception {
        for (int round = 0; round < 5; round++) {
            Scope scope = newScope(false);
            int folio = ProtocolNumberHttp.createFolio(
                    mockMvc, 200 + round, 2026, "Nuevo", scope.typeId, scope.notaryId);
            int before = ProtocolNumberHttp.deedCount(jdbc);
            List<Integer> statuses = runTogether(2, index -> ProtocolNumberHttp.postDeed(
                    mockMvc, 10 + index, folio, "gap ok " + index).getResponse().getStatus());
            assertThat(statuses.stream().filter(status -> status == 201).count()).isEqualTo(1);
            assertThat(statuses.stream().filter(status -> status == 409).count()).isEqualTo(1);
            assertThat(ProtocolNumberHttp.deedCount(jdbc)).isEqualTo(before + 1);
            assertThat(ProtocolNumberHttp.folioDeedId(jdbc, folio)).isNotNull();
        }
    }

    @Test
    @DisplayName("deletingAndLinkingTheSameFolioAtOnceLeavesNoDeedPointingToAMissingFolio")
    void deletingAndLinkingTheSameFolioAtOnceLeavesNoDeedPointingToAMissingFolio() throws Exception {
        Scope scope = newScope(false);
        assertDeleteAndLink(scope, true);
        assertDeleteAndLink(scope, false);
    }

    @Test
    @DisplayName("twentyAuxiliaryStartsAtOnceGetTwentyConsecutiveNumbers")
    void twentyAuxiliaryStartsAtOnceGetTwentyConsecutiveNumbers() throws Exception {
        Scope scope = newScope(true);
        List<Integer> folios = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            folios.add(ProtocolNumberHttp.createFolio(mockMvc, 300 + i, 2026, "Nuevo", scope.typeId, scope.notaryId));
        }

        List<Integer> statuses = runTogether(20, index -> ProtocolNumberHttp.startAuxiliary(
                mockMvc, folios.get(index), "aux " + index).getResponse().getStatus());

        assertThat(statuses).containsOnly(201);
        List<Integer> numbers = jdbc.query(
                """
                SELECT d.number FROM deeds d
                JOIN folios f ON f.fk_id_deed = d.id
                WHERE f.fk_id_notary_person = ? AND f.year_number = 2026
                ORDER BY d.number
                """,
                (rs, row) -> rs.getInt(1),
                scope.notaryId);
        assertThat(numbers).hasSize(20);
        assertThat(numbers).doesNotHaveDuplicates();
        assertThat(numbers.get(19) - numbers.get(0)).isEqualTo(19);
    }

    @Test
    @DisplayName("movingFoliosBetweenTwoNotariesInBothDirectionsAtOnceDoesNotDeadlock")
    void movingFoliosBetweenTwoNotariesInBothDirectionsAtOnceDoesNotDeadlock() throws Exception {
        Scope left = newScope(false);
        int rightNotary = ProtocolNumberHttp.createNotary(
                mockMvc, "2614mv" + (System.nanoTime() % 100000), (int) (System.nanoTime() % 100000));
        int leftFolio = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", left.typeId, left.notaryId);
        int rightFolio = ProtocolNumberHttp.createFolio(mockMvc, 1, 2026, "Nuevo", left.typeId, rightNotary);

        List<Integer> statuses = runTogether(2, index -> {
            if (index == 0) {
                return ProtocolNumberHttp.putFolio(
                        mockMvc, leftFolio, 1, 2026, "Nuevo", left.typeId, rightNotary, null)
                        .getResponse().getStatus();
            }
            return ProtocolNumberHttp.putFolio(
                    mockMvc, rightFolio, 1, 2026, "Nuevo", left.typeId, left.notaryId, null)
                    .getResponse().getStatus();
        });
        assertThat(statuses).allMatch(status -> status == 200 || status == 409);
    }

    private void assertDeleteAndLink(Scope scope, boolean deleteFirst) throws Exception {
        int folio = ProtocolNumberHttp.createFolio(
                mockMvc, deleteFirst ? 410 : 411, 2026, "Nuevo", scope.typeId, scope.notaryId);
        int before = ProtocolNumberHttp.deedCount(jdbc);
        List<Integer> statuses = runTogether(2, index -> {
            boolean delete = deleteFirst ? index == 0 : index == 1;
            if (delete) {
                return ProtocolNumberHttp.deleteFolio(mockMvc, folio).getResponse().getStatus();
            }
            return ProtocolNumberHttp.postDeed(mockMvc, 20, folio, "link").getResponse().getStatus();
        });
        boolean deleted = statuses.contains(204);
        boolean linked = statuses.contains(201);
        assertThat(deleted ^ linked).isTrue();
        if (linked) {
            assertThat(ProtocolNumberHttp.folioExists(jdbc, folio)).isTrue();
            assertThat(ProtocolNumberHttp.folioDeedId(jdbc, folio)).isNotNull();
        } else {
            assertThat(ProtocolNumberHttp.deedCount(jdbc)).isEqualTo(before);
        }
        Integer dangling = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM deeds d
                WHERE NOT EXISTS (SELECT 1 FROM folios f WHERE f.fk_id_deed = d.id)
                  AND d.body LIKE 'Protocol deed 20'
                """,
                Integer.class);
        if (deleted) {
            assertThat(dangling).isZero();
        }
    }

    private Scope newScope(boolean auxiliary) throws Exception {
        long nonce = System.nanoTime() % 100000;
        int notary = ProtocolNumberHttp.createNotary(mockMvc, "2614c" + nonce, (int) nonce);
        int type = ProtocolNumberHttp.createFolioType(mockMvc, "Protocol " + nonce, auxiliary);
        return new Scope(notary, type);
    }

    private List<Integer> runTogether(int n, IndexedCall call) throws Exception {
        CyclicBarrier start = new CyclicBarrier(n);
        try (ExecutorService pool = Executors.newFixedThreadPool(n)) {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int index = i;
                tasks.add(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return call.run(index);
                });
            }
            List<Future<Integer>> futures = pool.invokeAll(tasks, 30, TimeUnit.SECONDS);
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(30, TimeUnit.SECONDS));
            }
            return statuses;
        }
    }

    private List<Integer> runTogether(int n, Callable<Integer> call) throws Exception {
        return runTogether(n, index -> call.call());
    }

    @FunctionalInterface
    private interface IndexedCall {
        int run(int index) throws Exception;
    }

    private record Scope(int notaryId, int typeId) {
    }
}
