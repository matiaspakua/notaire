package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.licensis.notaire.adapter.out.persistence.role.Role;
import com.licensis.notaire.business.User;
import com.licensis.notaire.config.JwtTokenService;
import com.licensis.notaire.adapter.out.persistence.role.RoleRepository;
import com.licensis.notaire.repository.UserRepository;
import com.licensis.notaire.security.ApiModulePathRegistry;

/**
 * Module grant matrix for every key in {@link ApiModulePathRegistry} (issue #2006).
 *
 * <p>Cross-notary IDOR is excluded by deployment (one database per office, ADR-029),
 * not by an object-level check. This test does not plant a second tenant or a
 * production credential.</p>
 */
@SpringBootTest
@ActiveProfiles("test-h2")
@Transactional
@DisplayName("Module authorization matrix (issue #2006)")
class ModuleAuthorizationMatrixIntegrationTest {

    private record ModuleCall(String module, String path, String userType) {
    }

    private static final List<ModuleCall> CALLS = List.of(
            new ModuleCall("usuarios", "/api/v1/users", "ADMIN"),
            new ModuleCall("administracion", "/api/v1/concepts", "EMPLEADO"),
            new ModuleCall("auditoria", "/api/v1/audit-log", "ADMIN"),
            new ModuleCall("personas", "/api/v1/people", "EMPLEADO"),
            new ModuleCall("presupuestos", "/api/v1/payments", "EMPLEADO"),
            new ModuleCall("tramites", "/api/v1/procedures", "EMPLEADO"),
            new ModuleCall("escrituras", "/api/v1/deeds", "EMPLEADO"),
            new ModuleCall("workflows", "/api/v1/workflow-definition", "EMPLEADO"));

    private static final List<String> NOTARY_ADMIN_PATHS = List.of(
            "/api/v1/users",
            "/api/v1/roles",
            "/api/v1/audit-log");

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private JwtTokenService jwtTokenService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;

    private MockMvc mockMvc;

    static Stream<ModuleCall> calls() {
        return CALLS.stream();
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    @DisplayName("should cover every module the path registry declares")
    void shouldCoverEveryModuleThePathRegistryDeclares() throws Exception {
        assertThat(declaredModules()).containsExactlyInAnyOrderElementsOf(moduleNames());
        for (ModuleCall call : CALLS) {
            assertThat(ApiModulePathRegistry.requiredModule(call.path())).contains(call.module());
        }
    }

    @ParameterizedTest(name = "grant {0} allows {1}")
    @MethodSource("calls")
    @DisplayName("should allow a caller who holds the module")
    void shouldAllowACallerWhoHoldsTheModule(ModuleCall call) throws Exception {
        String token = tokenFor(call.userType(), List.of(call.module()));

        mockMvc.perform(get(call.path()).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @ParameterizedTest(name = "missing {0} denies {1}")
    @MethodSource("calls")
    @DisplayName("should deny a caller whose grants omit the module")
    void shouldDenyACallerWhoseGrantsOmitTheModule(ModuleCall call) throws Exception {
        List<String> withoutModule = moduleNames().stream().filter(name -> !name.equals(call.module())).toList();
        String token = tokenFor(call.userType(), withoutModule);

        mockMvc.perform(get(call.path()).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("should keep ESCRIBANO off user, role and audit administration (SR-16)")
    void shouldKeepEscribanoOffUserRoleAndAuditAdministration() throws Exception {
        String token = tokenFor("ESCRIBANO", moduleNames());

        for (String path : NOTARY_ADMIN_PATHS) {
            mockMvc.perform(get(path).header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("should answer 401 when a protected path has no caller")
    void shouldAnswer401WhenAProtectedPathHasNoCaller() throws Exception {
        mockMvc.perform(get("/api/v1/people")).andExpect(status().isUnauthorized());
    }

    private String tokenFor(String userType, List<String> modules) {
        Role role = new Role();
        role.setName("matrix-" + UUID.randomUUID());
        role.setDescription("test");
        role.setActive(true);
        role.setModulos(new ArrayList<>(modules));
        role = roleRepository.save(role);

        String username = "matrix-" + UUID.randomUUID();
        User user = new User(null, username, "not-a-login-password", true, userType);
        user.setRole(role);
        userRepository.save(user);
        return jwtTokenService.generateToken(username);
    }

    private static List<String> moduleNames() {
        return CALLS.stream().map(ModuleCall::module).toList();
    }

    private static Set<String> declaredModules() throws Exception {
        Field rules = ApiModulePathRegistry.class.getDeclaredField("RULES");
        rules.setAccessible(true);
        Set<String> modules = new TreeSet<>();
        for (Object rule : (List<?>) rules.get(null)) {
            Method module = rule.getClass().getDeclaredMethod("module");
            module.setAccessible(true);
            modules.add((String) module.invoke(rule));
        }
        return modules;
    }
}
