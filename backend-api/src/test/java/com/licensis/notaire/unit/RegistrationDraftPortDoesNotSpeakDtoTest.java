package com.licensis.notaire.unit;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.domain.registrationdraft.RegistrationDraftView;
import com.licensis.notaire.dto.DtoRegistrationDraft;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Registration draft application does not speak a legacy web DTO (#2485)")
class RegistrationDraftPortDoesNotSpeakDtoTest {

    @Test
    void registrationDraftApplicationSourcesDoNotImportTheDtoPackage() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.resolve(
                "backend-api/src/main/java/com/licensis/notaire/application"))) {
            files.filter(path -> path.toString().contains("/registrationdraft/") && path.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            if (Files.readString(path).contains("com.licensis.notaire.dto")) {
                                offenders.add(root.relativize(path).toString());
                            }
                        } catch (IOException ex) {
                            throw new IllegalStateException(ex);
                        }
                    });
        }
        assertThat(offenders).isEmpty();
    }

    @Test
    void aRegistrationDraftDtoRoundTripsThroughTheDomainView() {
        ObjectMapper json = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        LocalDate generated = java.time.Instant.ofEpochMilli(1_700_000_000_000L).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        LocalDate submitted = java.time.Instant.ofEpochMilli(1_700_086_400_000L).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        DtoRegistrationDraft dto = new DtoRegistrationDraft(
                4, 12, new BigDecimal("10.50"), "Generada", generated, submitted,
                "E-9", null, null, "seen", null, 8);
        RegistrationDraftView view = json.convertValue(dto, RegistrationDraftView.class);
        DtoRegistrationDraft back = json.convertValue(view, DtoRegistrationDraft.class);
        assertThat(view.status()).isEqualTo("Generada");
        assertThat(view.operationPrice()).isEqualByComparingTo("10.50");
        assertThat(back.getIdRegistrationDraft()).isEqualTo(4);
        assertThat(back.getNumber()).isEqualTo(12);
        assertThat(back.getDateGeneration()).isEqualTo(generated);
        assertThat(back.getDateSubmission()).isEqualTo(submitted);
        assertThat(back.getRegistryEntryNumber()).isEqualTo("E-9");
        assertThat(back.getRegistryNotes()).isEqualTo("seen");
        assertThat(back.getIdDeed()).isEqualTo(8);
    }

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isRegularFile(dir.resolve("CONSTITUTION.md"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repo root not found");
        }
        return dir;
    }
}
