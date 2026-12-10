package com.licensis.notaire.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class ProductionCredentialsGuard {

    private static final Logger log = LoggerFactory.getLogger(ProductionCredentialsGuard.class);
    private static final String PRODUCTION_ENVIRONMENT = "production";
    private static final String INSECURE_DEFAULT_VALUE = "admin";
    private static final int MIN_ACTUATOR_PASSWORD_LENGTH = 16;
    private static final Set<String> WEAK_ACTUATOR_VALUES = Set.of("admin", "password", "changeme", "secret", "root");
    private static final List<String> PLACEHOLDER_PREFIXES = List.of("change-me", "changeme");

    @Value("${app.environment:development}")
    private String environment;

    @Value("${spring.datasource.username}")
    private String datasourceUsername;

    @Value("${spring.datasource.password}")
    private String datasourcePassword;

    @Value("${actuator.security.username}")
    private String actuatorUsername;

    @Value("${actuator.security.password}")
    private String actuatorPassword;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.password:admin}")
    private String adminPassword;

    // Optional observability / admin-UI credentials. Empty means the service is
    // not configured for this deployment (prod compose least-privilege, #1044).
    @Value("${pgadmin.admin.password:}")
    private String pgAdminPassword;

    @Value("${grafana.admin.username:}")
    private String grafanaUsername;

    @Value("${grafana.admin.password:}")
    private String grafanaPassword;

    @Value("${postgres.exporter.username:}")
    private String exporterUsername;

    @Value("${postgres.exporter.password:}")
    private String exporterPassword;

    /** ADR-032 default stays OPTIONAL. Production should set ENFORCE (#1640 option A). */
    @Value("${notaire.mfa.policy:OPTIONAL}")
    private String mfaPolicy;

    @PostConstruct
    public void validateCredentials() {
        if (!PRODUCTION_ENVIRONMENT.equalsIgnoreCase(environment)) {
            return;
        }

        List<String> insecureProperties = new ArrayList<>();
        addIfDefault(insecureProperties, "spring.datasource.username", datasourceUsername);
        addIfDefault(insecureProperties, "spring.datasource.password", datasourcePassword);
        addIfWeakActuatorUsername(insecureProperties);
        addIfWeakActuatorPassword(insecureProperties);
        addIfDefault(insecureProperties, "app.admin.username", adminUsername);
        addIfDefault(insecureProperties, "app.admin.password", adminPassword);
        addIfConfiguredDefault(insecureProperties, "pgadmin.admin.password", pgAdminPassword);
        addIfConfiguredDefault(insecureProperties, "grafana.admin.username", grafanaUsername);
        addIfConfiguredDefault(insecureProperties, "grafana.admin.password", grafanaPassword);
        addIfConfiguredDefault(insecureProperties, "postgres.exporter.username", exporterUsername);
        addIfConfiguredDefault(insecureProperties, "postgres.exporter.password", exporterPassword);

        if (!insecureProperties.isEmpty()) {
            throw new IllegalStateException(
                    "Insecure credentials detected in production: " + String.join(", ", insecureProperties)
                    + ". Set private values before starting the application in this environment.");
        }
        warnIfMfaNotEnforced();
    }

    private void warnIfMfaNotEnforced() {
        if (mfaPolicy == null || "OPTIONAL".equalsIgnoreCase(mfaPolicy.trim()) || "OFF".equalsIgnoreCase(mfaPolicy.trim())) {
            log.warn("Production MFA policy is {}. Set NOTAIRE_MFA_POLICY=ENFORCE so ADMIN and NOTARY must enrol. "
                    + "OPTIONAL is the upgrade-safe default and does not require a second factor.",
                    mfaPolicy == null ? "OPTIONAL" : mfaPolicy.trim());
        }
    }

    private void addIfWeakActuatorUsername(List<String> insecureProperties) {
        if (isBlank(actuatorUsername) || isWeakValue(actuatorUsername)) {
            insecureProperties.add("actuator.security.username");
        }
    }

    private void addIfWeakActuatorPassword(List<String> insecureProperties) {
        if (isBlank(actuatorPassword) || actuatorPassword.length() < MIN_ACTUATOR_PASSWORD_LENGTH
                || isWeakValue(actuatorPassword) || hasPlaceholderPrefix(actuatorPassword)) {
            insecureProperties.add("actuator.security.password");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isWeakValue(String value) {
        return WEAK_ACTUATOR_VALUES.contains(value.toLowerCase(Locale.ROOT));
    }

    private static boolean hasPlaceholderPrefix(String value) {
        String lowerCased = value.toLowerCase(Locale.ROOT);
        return PLACEHOLDER_PREFIXES.stream().anyMatch(lowerCased::startsWith);
    }

    private void addIfDefault(List<String> insecureProperties, String propertyName, String value) {
        if (INSECURE_DEFAULT_VALUE.equals(value)) {
            insecureProperties.add(propertyName);
        }
    }

    /**
     * Validates optional service credentials only when they are present.
     * Blank/null means the service is not part of this deployment (issue #1044).
     */
    private void addIfConfiguredDefault(List<String> insecureProperties, String propertyName, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        addIfDefault(insecureProperties, propertyName, value);
    }
}
