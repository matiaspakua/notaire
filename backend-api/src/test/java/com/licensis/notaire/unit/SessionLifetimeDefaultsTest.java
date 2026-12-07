package com.licensis.notaire.unit;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * ASVS 3.3.2 Level 2 asks for re-authentication after 12 hours (issue #2547).
 */
@DisplayName("Session lifetime defaults")
class SessionLifetimeDefaultsTest {

    private static final long TWELVE_HOURS_MS = 12L * 60L * 60L * 1000L;
    private static final long TWELVE_HOURS_SECONDS = 12L * 60L * 60L;

    @Test
    @DisplayName("Should default the JWT and the session cookie to 12 hours")
    void shouldDefaultSessionToTwelveHours() throws Exception {
        String properties = Files.readString(Path.of("src/main/resources/application.properties"));
        String jwt = Files.readString(Path.of(
                "src/main/java/com/licensis/notaire/config/JwtTokenService.java"));
        String cookie = Files.readString(Path.of(
                "src/main/java/com/licensis/notaire/config/AuthCookieService.java"));

        assertThat(properties).contains("jwt.expiration-ms=${JWT_EXPIRATION_MS:" + TWELVE_HOURS_MS + "}");
        assertThat(properties).contains(
                "auth.cookie.max-age-seconds=${AUTH_COOKIE_MAX_AGE_SECONDS:" + TWELVE_HOURS_SECONDS + "}");
        assertThat(jwt).contains("jwt.expiration-ms:" + TWELVE_HOURS_MS);
        assertThat(cookie).contains("auth.cookie.max-age-seconds:" + TWELVE_HOURS_SECONDS);
    }
}
