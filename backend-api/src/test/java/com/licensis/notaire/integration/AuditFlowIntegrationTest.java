package com.licensis.notaire.integration;

import com.licensis.notaire.business.AuditRecord;
import com.licensis.notaire.business.User;
import com.licensis.notaire.repository.AuditRecordRepository;
import com.licensis.notaire.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test-h2")
@DisplayName("AuditoriaFlow end-to-end integration test")
class AuditFlowIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private AuditRecordRepository auditRepository;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        Optional<User> admin = userRepository.findAll().stream()
                .filter(u -> "admin".equalsIgnoreCase(u.getName()))
                .findFirst();
        admin.ifPresent(user -> SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user.getName(), "n/a",
                        AuthorityUtils.createAuthorityList("ROLE_USER"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should write an audit row when authenticated user performs a business mutation")
    void shouldWriteAuditRowWhenAuthenticatedHitController() throws Exception {
        long before = auditRepository.count();

        // Only state-changing operations are audited; a POST (create) qualifies.
        mockMvc.perform(post("/api/v1/management-statuses")
                        .contentType("application/json")
                        .content("{\"name\":\"Audit IT\",\"notes\":\"audit flow\"}"))
                .andExpect(status().isCreated());

        long after = auditRepository.count();
        assertThat(after).isGreaterThan(before);

        // The latest audit row must describe a "ManagementStatuses" creation.
        boolean hasMatch = auditRepository.findAll().stream()
                .anyMatch(r -> "ManagementStatuses".equals(r.getModule())
                        && r.getOperationDetail() != null
                        && r.getOperationDetail().toLowerCase().contains("creation"));
        assertThat(hasMatch).isTrue();
    }

    @Test
    @DisplayName("A create writes exactly one record with its module, detail, user and time")
    void createWritesExactlyOneRecordWithItsContent() throws Exception {
        Set<Integer> beforeIds = auditRepository.findAll().stream()
                .map(AuditRecord::getIdAuditRecord)
                .collect(Collectors.toSet());
        Date before = new Date();

        mockMvc.perform(post("/api/v1/management-statuses")
                        .contentType("application/json")
                        .content("{\"name\":\"Audit IT exact\",\"notes\":\"audit flow exact\"}"))
                .andExpect(status().isCreated());

        Date after = new Date();
        List<AuditRecord> added = auditRepository.findAll().stream()
                .filter(record -> !beforeIds.contains(record.getIdAuditRecord()))
                .toList();
        assertThat(added).hasSize(1);
        AuditRecord written = added.get(0);
        assertThat(written.getModule()).isEqualTo("ManagementStatuses");
        assertThat(written.getOperationDetail()).isEqualTo("Creation of new managementstatus");
        assertThat(written.getFkIdUser()).isNotNull();
        User recorded = userRepository.findById(written.getFkIdUser().getIdUser()).orElseThrow();
        assertThat(recorded.getName()).isEqualToIgnoringCase("admin");
        assertThat(written.getDate()).isAfterOrEqualTo(before).isBeforeOrEqualTo(after);
    }

    @Test
    @DisplayName("Should NOT audit read-only GET operations")
    void shouldNotAuditReadOnlyGets() throws Exception {
        long before = auditRepository.count();

        // GET is a read; it must not produce an audit record.
        mockMvc.perform(get("/api/v1/concepts"))
                .andExpect(status().isOk());

        long after = auditRepository.count();
        assertThat(after).isEqualTo(before);
    }

    @Test
    @DisplayName("Should NOT audit reads of the audit endpoint itself")
    void shouldNotAuditReadsOfTheAuditEndpoint() throws Exception {
        long before = auditRepository.count();

        mockMvc.perform(get("/api/v1/audit-log"))
                .andExpect(status().isOk());

        long after = auditRepository.count();
        assertThat(after).isEqualTo(before);
    }

    @Test
    @DisplayName("Should expose audit records via paginated DTO endpoint")
    void shouldExposeAuditRecordsViaPaginatedDtoEndpoint() throws Exception {
        // First, generate an audit row.
        mockMvc.perform(get("/api/v1/concepts")).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/audit-log?page=0&size=5&sort=date,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    @DisplayName("Should support filtering audit records by module")
    void shouldFilterAuditRecordsByModule() throws Exception {
        mockMvc.perform(get("/api/v1/concepts")).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/audit-log?page=0&size=10&module=Concepts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
}
