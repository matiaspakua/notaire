package com.licensis.notaire.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.test.util.ReflectionTestUtils;

import com.licensis.notaire.config.ProductionCredentialsGuard;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@DisplayName("ProductionCredentialsGuard (issues #565, #651, #1044)")
class ProductionCredentialsGuardTest {

    private static final String SAFE_DATASOURCE_USERNAME = "notaire_app";
    private static final String SAFE_DATASOURCE_PASSWORD = "s3cur3-pass";
    private static final String SAFE_ACTUATOR_USERNAME = "custom-actuator";
    private static final String SAFE_ACTUATOR_PASSWORD = "s3cur3-actuator-pass2";
    private static final String SAFE_ADMIN_USERNAME = "custom-admin";
    private static final String SAFE_ADMIN_PASSWORD = "s3cur3-pass3";
    private static final String SAFE_PGADMIN_PASSWORD = "s3cur3-pass4";
    private static final String SAFE_GRAFANA_USERNAME = "custom-grafana";
    private static final String SAFE_GRAFANA_PASSWORD = "s3cur3-pass5";
    private static final String SAFE_EXPORTER_USERNAME = "custom-exporter";
    private static final String SAFE_EXPORTER_PASSWORD = "s3cur3-pass6";

    private ProductionCredentialsGuard guardWith(String environment) {
        return guardWith(environment, SAFE_DATASOURCE_USERNAME, SAFE_DATASOURCE_PASSWORD,
                SAFE_ACTUATOR_USERNAME, SAFE_ACTUATOR_PASSWORD, SAFE_ADMIN_USERNAME, SAFE_ADMIN_PASSWORD,
                SAFE_PGADMIN_PASSWORD, SAFE_GRAFANA_USERNAME, SAFE_GRAFANA_PASSWORD,
                SAFE_EXPORTER_USERNAME, SAFE_EXPORTER_PASSWORD);
    }

    private ProductionCredentialsGuard guardWith(String environment, String datasourceUsername,
            String datasourcePassword, String actuatorUsername, String actuatorPassword,
            String adminUsername, String adminPassword) {
        return guardWith(environment, datasourceUsername, datasourcePassword, actuatorUsername, actuatorPassword,
                adminUsername, adminPassword, SAFE_PGADMIN_PASSWORD, SAFE_GRAFANA_USERNAME, SAFE_GRAFANA_PASSWORD,
                SAFE_EXPORTER_USERNAME, SAFE_EXPORTER_PASSWORD);
    }

    private ProductionCredentialsGuard guardWith(String environment, String datasourceUsername,
            String datasourcePassword, String actuatorUsername, String actuatorPassword,
            String adminUsername, String adminPassword, String pgAdminPassword, String grafanaUsername,
            String grafanaPassword) {
        return guardWith(environment, datasourceUsername, datasourcePassword, actuatorUsername, actuatorPassword,
                adminUsername, adminPassword, pgAdminPassword, grafanaUsername, grafanaPassword,
                SAFE_EXPORTER_USERNAME, SAFE_EXPORTER_PASSWORD);
    }

    private ProductionCredentialsGuard guardWith(String environment, String datasourceUsername,
            String datasourcePassword, String actuatorUsername, String actuatorPassword,
            String adminUsername, String adminPassword, String pgAdminPassword, String grafanaUsername,
            String grafanaPassword, String exporterUsername, String exporterPassword) {
        ProductionCredentialsGuard guard = new ProductionCredentialsGuard();
        ReflectionTestUtils.setField(guard, "environment", environment);
        ReflectionTestUtils.setField(guard, "datasourceUsername", datasourceUsername);
        ReflectionTestUtils.setField(guard, "datasourcePassword", datasourcePassword);
        ReflectionTestUtils.setField(guard, "actuatorUsername", actuatorUsername);
        ReflectionTestUtils.setField(guard, "actuatorPassword", actuatorPassword);
        ReflectionTestUtils.setField(guard, "adminUsername", adminUsername);
        ReflectionTestUtils.setField(guard, "adminPassword", adminPassword);
        ReflectionTestUtils.setField(guard, "pgAdminPassword", pgAdminPassword);
        ReflectionTestUtils.setField(guard, "grafanaUsername", grafanaUsername);
        ReflectionTestUtils.setField(guard, "grafanaPassword", grafanaPassword);
        ReflectionTestUtils.setField(guard, "exporterUsername", exporterUsername);
        ReflectionTestUtils.setField(guard, "exporterPassword", exporterPassword);
        return guard;
    }

    @Test
    @DisplayName("Should reject default datasource password in production")
    void shouldRejectDefaultDatasourcePasswordInProduction() {
        ProductionCredentialsGuard guard = guardWith("production", SAFE_DATASOURCE_USERNAME, "admin",
                SAFE_ACTUATOR_USERNAME, SAFE_ACTUATOR_PASSWORD, SAFE_ADMIN_USERNAME, SAFE_ADMIN_PASSWORD);

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("spring.datasource.password");
    }

    @Test
    @DisplayName("Should reject default actuator credentials in production")
    void shouldRejectDefaultActuatorCredentialsInProduction() {
        ProductionCredentialsGuard guard = guardWith("production", SAFE_DATASOURCE_USERNAME,
                SAFE_DATASOURCE_PASSWORD, "admin", "admin", SAFE_ADMIN_USERNAME, SAFE_ADMIN_PASSWORD);

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("actuator.security.username")
                .hasMessageContaining("actuator.security.password");
    }

    @Test
    @DisplayName("Should reject default seeded admin credentials in production (issue #651)")
    void shouldRejectDefaultAdminSeedCredentialsInProduction() {
        ProductionCredentialsGuard guard = guardWith("production", SAFE_DATASOURCE_USERNAME,
                SAFE_DATASOURCE_PASSWORD, SAFE_ACTUATOR_USERNAME, SAFE_ACTUATOR_PASSWORD, "admin", "admin");

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("app.admin.username")
                .hasMessageContaining("app.admin.password");
    }

    @Test
    @DisplayName("Should reject default pgAdmin password in production (issue #672)")
    void shouldRejectDefaultPgAdminPasswordInProduction() {
        ProductionCredentialsGuard guard = guardWith("production", SAFE_DATASOURCE_USERNAME,
                SAFE_DATASOURCE_PASSWORD, SAFE_ACTUATOR_USERNAME, SAFE_ACTUATOR_PASSWORD, SAFE_ADMIN_USERNAME,
                SAFE_ADMIN_PASSWORD, "admin", SAFE_GRAFANA_USERNAME, SAFE_GRAFANA_PASSWORD);

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("pgadmin.admin.password");
    }

    @Test
    @DisplayName("Should reject default Grafana credentials in production (issue #672)")
    void shouldRejectDefaultGrafanaCredentialsInProduction() {
        ProductionCredentialsGuard guard = guardWith("production", SAFE_DATASOURCE_USERNAME,
                SAFE_DATASOURCE_PASSWORD, SAFE_ACTUATOR_USERNAME, SAFE_ACTUATOR_PASSWORD, SAFE_ADMIN_USERNAME,
                SAFE_ADMIN_PASSWORD, SAFE_PGADMIN_PASSWORD, "admin", "admin");

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("grafana.admin.username")
                .hasMessageContaining("grafana.admin.password");
    }

    @Test
    @DisplayName("Should reject default postgres-exporter credentials in production (issue #675)")
    void shouldRejectDefaultExporterCredentialsInProduction() {
        ProductionCredentialsGuard guard = guardWith("production", SAFE_DATASOURCE_USERNAME,
                SAFE_DATASOURCE_PASSWORD, SAFE_ACTUATOR_USERNAME, SAFE_ACTUATOR_PASSWORD, SAFE_ADMIN_USERNAME,
                SAFE_ADMIN_PASSWORD, SAFE_PGADMIN_PASSWORD, SAFE_GRAFANA_USERNAME, SAFE_GRAFANA_PASSWORD,
                "admin", "admin");

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("postgres.exporter.username")
                .hasMessageContaining("postgres.exporter.password");
    }

    @Test
    @DisplayName("Should accept non-default credentials in production")
    void shouldAcceptNonDefaultCredentialsInProduction() {
        ProductionCredentialsGuard guard = guardWith("production");

        assertThatCode(guard::validateCredentials).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should warn when production leaves MFA OPTIONAL and stay quiet for ENFORCE (#1640)")
    void shouldWarnWhenProductionMfaIsOptional() {
        ProductionCredentialsGuard optional = guardWith("production");
        ReflectionTestUtils.setField(optional, "mfaPolicy", "OPTIONAL");
        List<ILoggingEvent> optionalEvents = capture(optional::validateCredentials);
        assertThat(optionalEvents).anyMatch(event -> event.getLevel() == Level.WARN
                && event.getFormattedMessage().contains("NOTAIRE_MFA_POLICY=ENFORCE"));

        ProductionCredentialsGuard enforced = guardWith("production");
        ReflectionTestUtils.setField(enforced, "mfaPolicy", "ENFORCE");
        assertThat(capture(enforced::validateCredentials))
                .noneMatch(event -> event.getFormattedMessage().contains("NOTAIRE_MFA_POLICY=ENFORCE"));

        ProductionCredentialsGuard development = guardWith("development");
        ReflectionTestUtils.setField(development, "mfaPolicy", "OPTIONAL");
        assertThat(capture(development::validateCredentials)).isEmpty();
    }

    private static List<ILoggingEvent> capture(Runnable action) {
        Logger logger = (Logger) LoggerFactory.getLogger(ProductionCredentialsGuard.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            action.run();
            return List.copyOf(appender.list);
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    @DisplayName("Should accept production without unused Grafana/pgAdmin/exporter credentials (issue #1044)")
    void shouldAcceptProductionWithoutUnusedObservabilityCredentials() {
        ProductionCredentialsGuard guard = guardWith(
                "production",
                SAFE_DATASOURCE_USERNAME,
                SAFE_DATASOURCE_PASSWORD,
                SAFE_ACTUATOR_USERNAME,
                SAFE_ACTUATOR_PASSWORD,
                SAFE_ADMIN_USERNAME,
                SAFE_ADMIN_PASSWORD,
                "",
                "",
                "",
                "",
                "");

        assertThatCode(guard::validateCredentials).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should accept production when unused-service credentials are null (issue #1044)")
    void shouldAcceptProductionWhenUnusedServiceCredentialsAreNull() {
        ProductionCredentialsGuard guard = guardWith(
                "production",
                SAFE_DATASOURCE_USERNAME,
                SAFE_DATASOURCE_PASSWORD,
                SAFE_ACTUATOR_USERNAME,
                SAFE_ACTUATOR_PASSWORD,
                SAFE_ADMIN_USERNAME,
                SAFE_ADMIN_PASSWORD,
                null,
                null,
                null,
                null,
                null);

        assertThatCode(guard::validateCredentials).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should not validate credentials outside production")
    void shouldSkipValidationOutsideProduction() {
        ProductionCredentialsGuard guard = guardWith("development", "admin", "admin", "admin", "admin",
                "admin", "admin", "admin", "admin", "admin", "admin", "admin");

        assertThatCode(guard::validateCredentials).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should treat environment check as case-insensitive")
    void shouldTreatEnvironmentAsCaseInsensitive() {
        ProductionCredentialsGuard guard = guardWith("PRODUCTION", SAFE_DATASOURCE_USERNAME, "admin",
                SAFE_ACTUATOR_USERNAME, SAFE_ACTUATOR_PASSWORD, SAFE_ADMIN_USERNAME, SAFE_ADMIN_PASSWORD);

        assertThatThrownBy(guard::validateCredentials).isInstanceOf(IllegalStateException.class);
    }

    private ProductionCredentialsGuard guardWithActuator(String environment, String username, String password) {
        return guardWith(environment, SAFE_DATASOURCE_USERNAME, SAFE_DATASOURCE_PASSWORD, username, password,
                SAFE_ADMIN_USERNAME, SAFE_ADMIN_PASSWORD);
    }

    @Test
    @DisplayName("Should reject actuator password shorter than 16 characters in production (issue #1639)")
    void shouldRejectShortActuatorPasswordInProduction() {
        ProductionCredentialsGuard guard = guardWithActuator("production", SAFE_ACTUATOR_USERNAME, "short-pass-15chr");

        assertThatCode(guard::validateCredentials).doesNotThrowAnyException();

        ProductionCredentialsGuard shortGuard = guardWithActuator("production", SAFE_ACTUATOR_USERNAME, "short-pass-15ch");

        assertThatThrownBy(shortGuard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("actuator.security.password");
    }

    @Test
    @DisplayName("Should reject deny-listed actuator password in production (issue #1639)")
    void shouldRejectDenyListedActuatorPasswordInProduction() {
        ProductionCredentialsGuard guard = guardWithActuator("production", SAFE_ACTUATOR_USERNAME, "PassWord");

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("actuator.security.password");
    }

    @Test
    @DisplayName("Should reject the .env.example placeholder as actuator password in production (issue #1639)")
    void shouldRejectPlaceholderActuatorPasswordInProduction() {
        ProductionCredentialsGuard guard = guardWithActuator("production", SAFE_ACTUATOR_USERNAME,
                "change-me-with-openssl-rand-hex-24");

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("actuator.security.password");
    }

    @Test
    @DisplayName("Should reject empty actuator credentials in production (issue #1639)")
    void shouldRejectEmptyActuatorCredentialsInProduction() {
        ProductionCredentialsGuard guard = guardWithActuator("production", "", null);

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("actuator.security.username")
                .hasMessageContaining("actuator.security.password");
    }

    @Test
    @DisplayName("Should reject deny-listed actuator user in production (issue #1639)")
    void shouldRejectDenyListedActuatorUserInProduction() {
        ProductionCredentialsGuard guard = guardWithActuator("production", "root", SAFE_ACTUATOR_PASSWORD);

        assertThatThrownBy(guard::validateCredentials)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("actuator.security.username");
    }

    @Test
    @DisplayName("Should not check actuator strength outside production (issue #1639)")
    void shouldSkipActuatorStrengthOutsideProduction() {
        ProductionCredentialsGuard guard = guardWithActuator("development", "admin", "short");

        assertThatCode(guard::validateCredentials).doesNotThrowAnyException();
    }
}
