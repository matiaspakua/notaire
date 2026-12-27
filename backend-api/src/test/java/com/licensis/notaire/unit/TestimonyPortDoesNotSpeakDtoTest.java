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
import com.licensis.notaire.domain.testimony.TestimonyMovementView;
import com.licensis.notaire.domain.testimony.TestimonyView;
import com.licensis.notaire.dto.DtoDeed;
import com.licensis.notaire.dto.DtoTestimony;
import com.licensis.notaire.dto.DtoTestimonyMovement;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Testimony application does not speak a legacy web DTO (#2485)")
class TestimonyPortDoesNotSpeakDtoTest {

    @Test
    void testimonyApplicationSourcesDoNotImportTheDtoPackage() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.resolve(
                "backend-api/src/main/java/com/licensis/notaire/application"))) {
            files.filter(path -> path.toString().contains("/testimony/") && path.toString().endsWith(".java"))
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
    void aTestimonyDtoRoundTripsThroughTheDomainViews() {
        ObjectMapper json = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        DtoDeed deed = new DtoDeed();
        deed.setIdDeed(5);
        deed.setNumber(9);
        DtoTestimonyMovement movement = new DtoTestimonyMovement();
        movement.setIdTestimonyMovement(3);
        movement.setCardNumber(4);
        movement.setDateEntry(java.time.Instant.ofEpochMilli(1_700_000_000_000L).atZone(java.time.ZoneOffset.UTC).toLocalDate());
        movement.setNotes("seen");
        DtoTestimony nested = new DtoTestimony();
        nested.setIdTestimony(8);
        movement.setTestimony(nested);
        DtoTestimony dto = new DtoTestimony();
        dto.setIdTestimony(8);
        dto.setNumber(2);
        dto.setFlagged(true);
        dto.setNotes("n");
        dto.setVersion(1);
        dto.setDeed(deed);
        dto.setTestimonyMovements(List.of(movement));

        TestimonyView view = json.convertValue(dto, TestimonyView.class);
        DtoTestimony back = json.convertValue(view, DtoTestimony.class);
        TestimonyMovementView movementView = json.convertValue(movement, TestimonyMovementView.class);
        DtoTestimonyMovement movementBack = json.convertValue(movementView, DtoTestimonyMovement.class);

        assertThat(view.deed().get("idDeed")).isEqualTo(5);
        assertThat(view.flagged()).isTrue();
        assertThat(back.getDeed().getIdDeed()).isEqualTo(5);
        assertThat(back.getNumber()).isEqualTo(2);
        assertThat(back.isFlagged()).isTrue();
        assertThat(back.getTestimonyMovements()).hasSize(1);
        assertThat(back.getTestimonyMovements().get(0).getCardNumber()).isEqualTo(4);
        assertThat(movementBack.getTestimony().getIdTestimony()).isEqualTo(8);
        assertThat(movementBack.getDateEntry()).isEqualTo(movement.getDateEntry());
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
