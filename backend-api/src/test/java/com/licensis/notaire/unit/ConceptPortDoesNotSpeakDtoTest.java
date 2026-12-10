package com.licensis.notaire.unit;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.domain.concept.ConceptView;
import com.licensis.notaire.dto.DtoBudgetTemplate;
import com.licensis.notaire.dto.DtoConcept;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Concept application does not speak a legacy web DTO (#2485)")
class ConceptPortDoesNotSpeakDtoTest {

    @Test
    void conceptApplicationSourcesDoNotImportTheDtoPackage() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.resolve(
                "backend-api/src/main/java/com/licensis/notaire/application"))) {
            files.filter(path -> path.toString().contains("/concept/") && path.toString().endsWith(".java"))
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
    void aConceptDtoRoundTripsThroughTheDomainView() {
        ObjectMapper json = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        DtoBudgetTemplate template = new DtoBudgetTemplate();
        template.setNotes("stamp");
        DtoConcept dto = new DtoConcept();
        dto.setIdConcept(4);
        dto.setName("Stamp");
        dto.setValue(new BigDecimal("10.50"));
        dto.setPercentage(15);
        dto.setVersion(2);
        dto.setEnabled(true);
        dto.setFixed(true);
        dto.setBudgetTemplates(List.of(template));
        dto.setValid(false);

        ConceptView view = json.convertValue(dto, ConceptView.class);
        DtoConcept back = json.convertValue(view, DtoConcept.class);

        assertThat(view.fixed()).isTrue();
        assertThat(view.budgetTemplates()).hasSize(1);
        assertThat(view.budgetTemplates().get(0).get("notes")).isEqualTo("stamp");
        assertThat(back.getIdConcept()).isEqualTo(4);
        assertThat(back.getName()).isEqualTo("Stamp");
        assertThat(back.getValue()).isEqualByComparingTo("10.50");
        assertThat(back.getPercentage()).isEqualTo(15);
        assertThat(back.getVersion()).isEqualTo(2);
        assertThat(back.getEnabled()).isTrue();
        assertThat(back.isFixed()).isTrue();
        assertThat(back.getBudgetTemplates()).hasSize(1);
        assertThat(back.getBudgetTemplates().get(0).getNotes()).isEqualTo("stamp");
        assertThat(back.isValid()).isTrue();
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
