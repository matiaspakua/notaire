package com.licensis.notaire.unit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.domain.procedure.ProcedureFolderView;
import com.licensis.notaire.domain.procedure.ProcedureTypeView;
import com.licensis.notaire.dto.DtoProcedureFolder;
import com.licensis.notaire.dto.DtoProcedureTemplate;
import com.licensis.notaire.dto.DtoProcedureType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Procedure application does not speak a legacy web DTO (#2485)")
class ProcedurePortDoesNotSpeakDtoTest {

    @Test
    void procedureApplicationSourcesDoNotImportTheDtoPackage() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.resolve(
                "backend-api/src/main/java/com/licensis/notaire/application"))) {
            files.filter(path -> path.toString().contains("/procedure/") && path.toString().endsWith(".java"))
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
    void aProcedureDtoRoundTripsThroughTheDomainViews() {
        ObjectMapper json = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        DtoProcedureTemplate template = new DtoProcedureTemplate();
        template.setNotes("deed copy");
        DtoProcedureType dto = new DtoProcedureType();
        dto.setIdProcedureType(4);
        dto.setName("Compraventa");
        dto.setIsArchived(true);
        dto.setIsRegistered(false);
        dto.setAssociatesProperties(true);
        dto.setNotes("seen");
        dto.setEnabled(true);
        dto.setVersion(3);
        dto.setTemplateProcedures(List.of(template));
        dto.setWorkflowDefinitionId(7);
        dto.setWorkflowDefinitionName("Active");
        dto.put("extra", "ignored");

        ProcedureTypeView view = json.convertValue(dto, ProcedureTypeView.class);
        DtoProcedureType back = json.convertValue(view, DtoProcedureType.class);

        assertThat(view.isArchived()).isTrue();
        assertThat(view.notes()).isEqualTo("seen");
        assertThat(view.templateProcedures()).hasSize(1);
        assertThat(view.templateProcedures().get(0).get("notes")).isEqualTo("deed copy");
        assertThat(back.getIdProcedureType()).isEqualTo(4);
        assertThat(back.getName()).isEqualTo("Compraventa");
        assertThat(back.getIsArchived()).isTrue();
        assertThat(back.getNotes()).isEqualTo("seen");
        assertThat(back.getDescription()).isEqualTo("seen");
        assertThat(back.getEnabled()).isTrue();
        assertThat(back.getVersion()).isEqualTo(3);
        assertThat(back.getTemplateProcedures()).hasSize(1);
        assertThat(back.getTemplateProcedures().get(0).getNotes()).isEqualTo("deed copy");
        assertThat(back.getWorkflowDefinitionId()).isEqualTo(7);
        assertThat(back.getWorkflowDefinitionName()).isEqualTo("Active");
        assertThat(back.isValid()).isTrue();
        assertThat(back.getBudgetTemplates()).isEmpty();

        DtoProcedureFolder folder = new DtoProcedureFolder(2, 4, "Espera", "missing", 8, 9);
        ProcedureFolderView folderView = json.convertValue(folder, ProcedureFolderView.class);
        DtoProcedureFolder folderBack = json.convertValue(folderView, DtoProcedureFolder.class);
        assertThat(folderView.number()).isEqualTo(4);
        assertThat(folderView.status()).isEqualTo("Espera");
        assertThat(folderBack.getIdFolder()).isEqualTo(2);
        assertThat(folderBack.getWaitReason()).isEqualTo("missing");
        assertThat(folderBack.getIdManagement()).isEqualTo(8);
        assertThat(folderBack.getIdProcedure()).isEqualTo(9);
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
