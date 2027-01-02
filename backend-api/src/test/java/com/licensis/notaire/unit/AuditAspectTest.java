package com.licensis.notaire.unit;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.licensis.notaire.audit.AuditAspect;
import com.licensis.notaire.adapter.in.web.deed.DeedController;
import com.licensis.notaire.adapter.in.web.user.UserController;
import com.licensis.notaire.application.port.out.user.UserCatalogPort;
import com.licensis.notaire.domain.user.User;
import com.licensis.notaire.adapter.out.persistence.audit.AuditRecordService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("AuditAspect unit tests")
@ExtendWith(MockitoExtension.class)
class AuditAspectTest {

    @Mock
    private AuditRecordService auditService;

    @Mock
    private UserCatalogPort userCatalog;

    @Mock
    private JoinPoint joinPoint;

    @Mock
    private MethodSignature signature;

    private AuditAspect aspect;

    private User adminUser;

    @BeforeEach
    void setUp() {
        aspect = new AuditAspect(auditService, userCatalog);
        adminUser = User.restore(1, "admin", "stored-password-hash", true, "Escribano",
                null, null, null, null, null, 0);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    private void authenticateAs(String username) {
        UsernamePasswordAuthenticationToken token = new UsernamePasswordAuthenticationToken(
                username, "secret", AuthorityUtils.createAuthorityList("ROLE_USER"));
        SecurityContextHolder.getContext().setAuthentication(token);
    }

    /** Binds a mock HTTP request carrying the acting-user header to the current thread. */
    private void bindRequestWithUserHeader(String username) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (username != null) {
            request.addHeader(AuditAspect.ACTING_USER_HEADER, username);
        }
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private Method deedMethod(String name, Class<?>... params) throws NoSuchMethodException {
        return DeedController.class.getDeclaredMethod(name, params);
    }

    private Class<?> deedRequestClass() throws ClassNotFoundException {
        return Class.forName("com.licensis.notaire.adapter.in.web.deed.DeedController$DeedRequest");
    }

    private void stubJoinPoint(Class<?> target, Method method, Object[] args) {
        // Mockito.mock(target) yields a proxy whose getClass().getSimpleName()
        // is e.g. "DeedController$MockitoMock$xxx". The aspect handles
        // proxy class names by walking up the superclass chain, so we get back
        // the original controller name.
        Object targetInstance = org.mockito.Mockito.mock(target);
        lenient().when(joinPoint.getTarget()).thenReturn(targetInstance);
        lenient().when(joinPoint.getSignature()).thenReturn(signature);
        lenient().when(joinPoint.getArgs()).thenReturn(args);
        lenient().when(signature.getMethod()).thenReturn(method);
        lenient().when(signature.getDeclaringType()).thenAnswer(invocation -> target);
    }

    @Test
    @DisplayName("Should persist audit record when authenticated user performs a mutation")
    void shouldPersistAuditRecordWhenAuthenticatedUserPerformsMutation() throws Exception {
        authenticateAs("admin");
        when(userCatalog.findAll()).thenReturn(List.of(adminUser));

        Method method = deedMethod("create", deedRequestClass());
        stubJoinPoint(DeedController.class, method, new Object[]{null});

        aspect.auditAfterControllerInvocation(joinPoint);

        ArgumentCaptor<String> module = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> detail = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Date> date = ArgumentCaptor.forClass(Date.class);
        ArgumentCaptor<Integer> userId = ArgumentCaptor.forClass(Integer.class);
        verify(auditService).record(module.capture(), detail.capture(), date.capture(), userId.capture());
        assertThat(module.getValue()).isEqualTo("Deeds");
        assertThat(userId.getValue()).isEqualTo(adminUser.id());
        assertThat(date.getValue()).isNotNull();
        assertThat(detail.getValue()).isNotBlank();
    }

    @Test
    @DisplayName("Should NOT trust a spoofed X-Notaire-User header when there is no verified authentication (issue #555)")
    void shouldNotTrustSpoofedHeaderWhenNoSecurityContext() throws Exception {
        SecurityContextHolder.clearContext();
        bindRequestWithUserHeader("admin");
        lenient().when(userCatalog.findAll()).thenReturn(List.of(adminUser));

        Method method = deedMethod("update", Integer.class, deedRequestClass());
        stubJoinPoint(DeedController.class, method, new Object[]{5, null});

        aspect.auditAfterControllerInvocation(joinPoint);

        verify(auditService, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should skip read-only GET operations even for authenticated users")
    void shouldSkipReadOnlyGetOperations() throws NoSuchMethodException {
        authenticateAs("admin");
        Method method = deedMethod("getById", Integer.class);
        stubJoinPoint(DeedController.class, method, new Object[]{1});

        aspect.auditAfterControllerInvocation(joinPoint);

        verify(auditService, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should skip audit when no authentication and no header present")
    void shouldSkipAuditWhenNoActingUser() throws Exception {
        SecurityContextHolder.clearContext();
        Method method = deedMethod("create", deedRequestClass());
        stubJoinPoint(DeedController.class, method, new Object[]{null});

        aspect.auditAfterControllerInvocation(joinPoint);

        verify(auditService, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should skip audit when authenticated as anonymousUser")
    void shouldSkipAuditWhenAnonymousUser() throws Exception {
        authenticateAs("anonymousUser");
        Method method = deedMethod("create", deedRequestClass());
        stubJoinPoint(DeedController.class, method, new Object[]{null});

        aspect.auditAfterControllerInvocation(joinPoint);

        verify(auditService, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should skip audit when acting user not found in DB")
    void shouldSkipAuditWhenUserNotFound() throws Exception {
        authenticateAs("ghost");
        when(userCatalog.findAll()).thenReturn(List.of(adminUser));

        Method method = deedMethod("create", deedRequestClass());
        stubJoinPoint(DeedController.class, method, new Object[]{null});

        aspect.auditAfterControllerInvocation(joinPoint);

        verify(auditService, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should name the stored user when only capital letters differ")
    void shouldNameTheStoredUserWhenOnlyCapitalLettersDiffer() throws Exception {
        authenticateAs("ADMIN");
        when(userCatalog.findAll()).thenReturn(List.of(adminUser));

        Method method = deedMethod("create", deedRequestClass());
        stubJoinPoint(DeedController.class, method, new Object[]{null});

        aspect.auditAfterControllerInvocation(joinPoint);

        ArgumentCaptor<Integer> userId = ArgumentCaptor.forClass(Integer.class);
        verify(auditService).record(any(), any(), any(), userId.capture());
        assertThat(userId.getValue()).isEqualTo(adminUser.id());
        assertThat(adminUser.name()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Should swallow audit failures without throwing")
    void shouldSwallowAuditFailuresWithoutThrowing() throws NoSuchMethodException {
        authenticateAs("admin");
        when(userCatalog.findAll()).thenReturn(List.of(adminUser));
        lenient().doThrow(new RuntimeException("simulated DB failure"))
                .when(auditService).record(any(), any(), any(), any());

        Method method = deedMethod("delete", Integer.class);
        stubJoinPoint(DeedController.class, method, new Object[]{1});

        ListAppender<ILoggingEvent> appender = attachAuditLog();
        try {
            // Should not throw — the aspect must never break business flows.
            aspect.auditAfterControllerInvocation(joinPoint);
        } finally {
            detachAuditLog(appender);
        }

        verify(auditService).record(any(), any(), any(), any());
        assertThat(appender.list).anyMatch(event -> event.getLevel() == Level.WARN
                && event.getFormattedMessage().contains("Could not write audit record"));
        assertThat(appender.list).noneMatch(event -> event.getFormattedMessage().contains("stored-password-hash"));
    }

    @Test
    @DisplayName("Should log a warning when the user lookup fails")
    void shouldLogAWarningWhenTheUserLookupFails() throws Exception {
        authenticateAs("admin");
        when(userCatalog.findAll()).thenThrow(new RuntimeException("lookup failed"));

        Method method = deedMethod("create", deedRequestClass());
        stubJoinPoint(DeedController.class, method, new Object[]{null});

        ListAppender<ILoggingEvent> appender = attachAuditLog();
        try {
            aspect.auditAfterControllerInvocation(joinPoint);
        } finally {
            detachAuditLog(appender);
        }

        verify(auditService, never()).record(any(), any(), any(), any());
        assertThat(appender.list).anyMatch(event -> event.getLevel() == Level.WARN
                && event.getFormattedMessage().contains("Could not write audit record"));
        assertThat(appender.list).noneMatch(event -> event.getFormattedMessage().contains("stored-password-hash"));
    }

    private ListAppender<ILoggingEvent> attachAuditLog() {
        Logger logger = (Logger) LoggerFactory.getLogger(AuditAspect.class);
        logger.setLevel(Level.DEBUG);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }

    private void detachAuditLog(ListAppender<ILoggingEvent> appender) {
        Logger logger = (Logger) LoggerFactory.getLogger(AuditAspect.class);
        logger.detachAppender(appender);
    }

    @Test
    @DisplayName("Should resolve Users module from UserController mutation")
    void shouldResolveUsersModuleFromUserController() throws NoSuchMethodException, ClassNotFoundException {
        authenticateAs("admin");
        when(userCatalog.findAll()).thenReturn(List.of(adminUser));

        Class<?> requestClass = Class.forName("com.licensis.notaire.adapter.in.web.user.UserController$UserRequest");
        Method method = UserController.class.getDeclaredMethod("createUser", requestClass);
        stubJoinPoint(UserController.class, method, new Object[]{null});

        aspect.auditAfterControllerInvocation(joinPoint);

        ArgumentCaptor<String> module = ArgumentCaptor.forClass(String.class);
        verify(auditService).record(module.capture(), any(), any(), any());
        assertThat(module.getValue()).isEqualTo("Users");
    }

    @Test
    @DisplayName("Should expose controllerMethods pointcut method")
    void shouldExposeControllerMethodsPointcut() {
        // Coverage for the empty pointcut method.
        aspect.controllerMethods();
    }
}
