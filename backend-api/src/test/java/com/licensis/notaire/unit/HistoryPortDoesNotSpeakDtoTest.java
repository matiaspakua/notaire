package com.licensis.notaire.unit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.domain.history.HistorySummaryView;
import com.licensis.notaire.dto.DtoHistorySummary;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("History application does not speak a legacy web DTO (#2485)")
class HistoryPortDoesNotSpeakDtoTest {

    @Test
    void historyApplicationSourcesDoNotImportTheDtoPackage() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.resolve(
                "backend-api/src/main/java/com/licensis/notaire/application"))) {
            files.filter(path -> path.toString().contains("/history/") && path.toString().endsWith(".java"))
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
    void aHistoryDtoRoundTripsThroughTheDomainView() {
        ObjectMapper json = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        LocalDate date = java.time.Instant.ofEpochMilli(1_700_000_000_000L).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        DtoHistorySummary dto = new DtoHistorySummary(3, date, "seen", 4, 8, "Draft");
        HistorySummaryView view = json.convertValue(dto, HistorySummaryView.class);
        DtoHistorySummary back = json.convertValue(view, DtoHistorySummary.class);
        assertThat(view.statusManagementName()).isEqualTo("Draft");
        assertThat(back.idHistory()).isEqualTo(3);
        assertThat(back.date()).isEqualTo(date);
        assertThat(back.managementId()).isEqualTo(4);
        assertThat(back.notes()).isEqualTo("seen");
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
