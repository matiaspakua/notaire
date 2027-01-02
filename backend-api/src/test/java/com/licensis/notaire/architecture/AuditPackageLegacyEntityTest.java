package com.licensis.notaire.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * The audit package uses no old business entity or repository (#2656).
 * The R8 list is not read: an exception there does not hide a use here.
 */
@DisplayName("The audit package uses no old business entity or repository (#2656)")
class AuditPackageLegacyEntityTest {

    private static final String AUDIT_PACKAGE = "com.licensis.notaire.audit";
    private static final Set<String> OLD_ENTITIES = Set.of("Person", "User", "AuditRecord");
    private static final Pattern IMPORT = Pattern.compile(
            "^\\s*import\\s+(static\\s+)?(com\\.licensis\\.notaire\\.(?:business|repository)(?:\\.[A-Za-z0-9_.*]+)?(?:\\.[A-Za-z0-9_]+)*)\\s*;");
    private static final Pattern FULL_NAME = Pattern.compile(
            "com\\.licensis\\.notaire\\.(business|repository)\\.([A-Za-z0-9_]+)");

    @Test
    @DisplayName("auditPackageDependsOnNoOldEntityOrRepository")
    void auditPackageDependsOnNoOldEntityOrRepository() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(AUDIT_PACKAGE);
        assertThat(classes)
                .as("compiled classes of the audit package")
                .isNotEmpty();

        List<String> offenders = new ArrayList<>();
        for (JavaClass type : classes) {
            type.getDirectDependenciesFromSelf().forEach(dependency -> {
                String target = dependency.getTargetClass().getPackageName();
                if (isOldPackage(target)) {
                    offenders.add(simpleName(type.getName()) + " -> "
                            + simpleName(dependency.getTargetClass().getName()));
                }
            });
        }
        offenders.sort(String::compareTo);
        assertThat(offenders)
                .as("audit classes that depend on an old entity or repository")
                .isEmpty();
    }

    @Test
    @DisplayName("auditSourcesNameNoOldEntityOrRepository")
    void auditSourcesNameNoOldEntityOrRepository() throws IOException {
        Path root = auditSourceRoot();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(path -> path.toString().endsWith(".java")).sorted().toList();
        }
        assertThat(files)
                .as("source files of the audit package")
                .isNotEmpty();

        List<String> offenders = new ArrayList<>();
        for (Path file : files) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            offenders.addAll(namesIn(file.getFileName().toString().replace(".java", ""), source));
        }
        assertThat(offenders)
                .as("audit sources that name an old entity or repository")
                .isEmpty();
    }

    @Test
    @DisplayName("everyWayOfNamingAnOldEntityIsReported")
    void everyWayOfNamingAnOldEntityIsReported() {
        for (String entity : OLD_ENTITIES) {
            assertThat(namesIn("Sample", "import com.licensis.notaire.business." + entity + ";\nclass Sample {}\n"))
                    .containsExactly("Sample -> " + entity);
            assertThat(namesIn("Sample",
                    "import static com.licensis.notaire.business." + entity + ".class;\nclass Sample {}\n"))
                    .contains("Sample -> " + entity);
            assertThat(namesIn("Sample",
                    "class Sample { Object x = com.licensis.notaire.business." + entity + ".class; }\n"))
                    .containsExactly("Sample -> " + entity);
        }
        assertThat(namesIn("Sample", "import com.licensis.notaire.business.*;\nclass Sample {}\n"))
                .containsExactly("Sample -> business");
        assertThat(namesIn("Sample",
                "class Sample {\n  // import com.licensis.notaire.business.User;\n}\n"))
                .isEmpty();
        assertThat(namesIn("Sample",
                "import com.licensis.notaire.domain.user.User;\nclass Sample { User u; }\n"))
                .isEmpty();
        assertThat(namesIn("Sample",
                "import com.licensis.notaire.adapter.out.persistence.audit.AuditRecordService;\n"
                        + "class Sample { AuditRecordService s; }\n"))
                .isEmpty();
        assertThat(namesIn("Sample",
                "class Sample { String s = \"see // com.licensis.notaire.business.User\"; }\n"))
                .containsExactly("Sample -> User");
    }

    static List<String> namesIn(String className, String source) {
        String code = stripComments(source);
        Set<String> found = new TreeSet<>();
        for (String raw : code.split("\n")) {
            Matcher imported = IMPORT.matcher(raw);
            if (imported.find()) {
                found.add(className + " -> " + reportedName(imported.group(2)));
            }
        }
        Matcher full = FULL_NAME.matcher(code);
        while (full.find()) {
            found.add(className + " -> " + full.group(2));
        }
        return new ArrayList<>(found);
    }

    static String stripComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (c == '"' || c == '\'') {
                char quote = c;
                out.append(c);
                i++;
                while (i < source.length()) {
                    char inner = source.charAt(i);
                    out.append(inner);
                    if (inner == '\\' && i + 1 < source.length()) {
                        out.append(source.charAt(i + 1));
                        i += 2;
                        continue;
                    }
                    i++;
                    if (inner == quote) {
                        break;
                    }
                }
                continue;
            }
            if (c == '/' && i + 1 < source.length() && source.charAt(i + 1) == '/') {
                while (i < source.length() && source.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < source.length() && source.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < source.length() && !(source.charAt(i) == '*' && source.charAt(i + 1) == '/')) {
                    i++;
                }
                i = Math.min(source.length(), i + 2);
                continue;
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static String reportedName(String imported) {
        if (imported.endsWith(".*") || imported.equals("com.licensis.notaire.business")
                || imported.equals("com.licensis.notaire.repository")) {
            return imported.contains(".repository") ? "repository" : "business";
        }
        int dot = imported.lastIndexOf('.');
        return imported.substring(dot + 1);
    }

    private static boolean isOldPackage(String packageName) {
        return packageName.equals("com.licensis.notaire.business")
                || packageName.startsWith("com.licensis.notaire.business.")
                || packageName.equals("com.licensis.notaire.repository")
                || packageName.startsWith("com.licensis.notaire.repository.");
    }

    private static String simpleName(String name) {
        String top = name.replaceAll("\\$.*", "");
        int dot = top.lastIndexOf('.');
        return dot < 0 ? top : top.substring(dot + 1);
    }

    private static Path auditSourceRoot() {
        Path fromModule = Path.of("src/main/java/com/licensis/notaire/audit");
        if (Files.isDirectory(fromModule)) {
            return fromModule;
        }
        return Path.of("backend-api/src/main/java/com/licensis/notaire/audit");
    }
}
