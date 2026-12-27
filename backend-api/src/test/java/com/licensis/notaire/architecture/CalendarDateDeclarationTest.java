package com.licensis.notaire.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import com.licensis.notaire.business.AuditRecord;
import com.licensis.notaire.business.Budget;
import com.licensis.notaire.business.Copy;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.business.History;
import com.licensis.notaire.business.Payment;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.business.RegistrationDraft;
import com.licensis.notaire.business.SubmittedDocument;
import com.licensis.notaire.business.Substitution;
import com.licensis.notaire.business.TestimonyMovement;

/**
 * Issue #2617, scenario 11: every mapped DATE column is a LocalDate, every entity
 * date is a LocalDate except AuditRecord.date, and the only business date-time
 * left in the contract is DtoAuditRecord.date. A bad sample of each kind must
 * fail and name the field. Instant fields on login, session and rate-limit
 * entities stay moments in time.
 */
@DisplayName("LocalDate-only fields are declared as calendar days (#2617)")
class CalendarDateDeclarationTest {

    /** The one contract field that stays a moment in time. Size is fixed by this test. */
    static final Set<String> ALLOWED_DATE_TIME = Set.of("DtoAuditRecord.date");

    private static final List<MappedDate> MAPPED = List.of(
            new MappedDate(Deed.class, "dateDeedrecording", "deeds.deed_date"),
            new MappedDate(Deed.class, "dateRegistration", "deeds.registration_date"),
            new MappedDate(Person.class, "birthDate", "people.birth_date"),
            new MappedDate(DeedManagement.class, "dateStart", "deed_managements.start_date"),
            new MappedDate(History.class, "date", "history.event_date"),
            new MappedDate(Budget.class, "date", "budgets.budget_date"),
            new MappedDate(SubmittedDocument.class, "dateEntry", "submitted_documents.entry_date"),
            new MappedDate(SubmittedDocument.class, "dateExit", "submitted_documents.exit_date"),
            new MappedDate(SubmittedDocument.class, "dateDue", "submitted_documents.due_date"),
            new MappedDate(SubmittedDocument.class, "datePayment", "submitted_documents.payment_date"),
            new MappedDate(SubmittedDocument.class, "dateReleased", "submitted_documents.released_date"),
            new MappedDate(Copy.class, "datePrinting", "copies.print_date"),
            new MappedDate(Copy.class, "dateWithdrawal", "copies.pickup_date"),
            new MappedDate(TestimonyMovement.class, "dateEntry", "testimony_movements.entry_date"),
            new MappedDate(TestimonyMovement.class, "dateExit", "testimony_movements.exit_date"),
            new MappedDate(TestimonyMovement.class, "dateRegistration", "testimony_movements.registration_date"),
            new MappedDate(Payment.class, "date", "payments.payment_date"),
            new MappedDate(Substitution.class, "dateStart", "substitutions.start_date"),
            new MappedDate(Substitution.class, "dateEnd", "substitutions.end_date"),
            new MappedDate(RegistrationDraft.class, "dateGeneration", "registration_drafts.generation_date"),
            new MappedDate(RegistrationDraft.class, "dateSubmission", "registration_drafts.submission_date"),
            new MappedDate(RegistrationDraft.class, "dateReception", "registration_drafts.reception_date"),
            new MappedDate(RegistrationDraft.class, "dateCorrection", "registration_drafts.correction_date"));

    @Test
    @DisplayName("everyMappedDateColumnIsALocalDate")
    void everyMappedDateColumnIsALocalDate() {
        List<String> offenders = mappedDateOffenders(MAPPED);
        assertThat(offenders)
                .as("mapped DATE columns declared as a moment in time")
                .isEmpty();
    }

    @Test
    @DisplayName("aDateFieldDeclaredAsAMomentIsNamed")
    void aDateFieldDeclaredAsAMomentIsNamed() throws Exception {
        List<MappedDate> sample = List.of(new MappedDate(BadDateSample.class, "deedDate", "sample.deed_date"));
        assertThat(mappedDateOffenders(sample)).containsExactly("sample.deed_date");
    }

    @Test
    @DisplayName("everyEntityDateIsALocalDateExceptTheAuditMoment")
    void everyEntityDateIsALocalDateExceptTheAuditMoment() {
        List<Class<?>> entities = productionEntities();
        assertThat(entities)
                .as("production entities")
                .isNotEmpty()
                .contains(AuditRecord.class);
        assertThat(entityDateOffenders(entities))
                .as("entity dates declared as a moment in time")
                .isEmpty();
    }

    @Test
    @DisplayName("anEntityDateOutsideTheMappedListIsNamed")
    void anEntityDateOutsideTheMappedListIsNamed() {
        assertThat(entityDateOffenders(List.of(OutsideListDateSample.class)))
                .containsExactly("OutsideListDateSample.deedDate");
    }

    @Test
    @DisplayName("openapiDateTimeFieldsAreOnlyTheAuditMoment")
    void openapiDateTimeFieldsAreOnlyTheAuditMoment() throws IOException {
        assertThat(ALLOWED_DATE_TIME).hasSize(1);
        Path openapi = Path.of("openapi/openapi.yaml");
        if (!Files.exists(openapi)) {
            openapi = Path.of("backend-api/openapi/openapi.yaml");
        }
        String yaml = Files.readString(openapi, StandardCharsets.UTF_8);
        Set<String> found = schemaDateTimeFields(yaml);
        Set<String> unexpected = new TreeSet<>(found);
        unexpected.removeAll(ALLOWED_DATE_TIME);
        assertThat(unexpected)
                .as("date-time fields that are not the allowed audit moment")
                .isEmpty();
        assertThat(found).containsAll(ALLOWED_DATE_TIME);
    }

    @Test
    @DisplayName("paymentDateQueryParametersAreCalendarDays")
    void paymentDateQueryParametersAreCalendarDays() throws IOException {
        Path openapi = Path.of("openapi/openapi.yaml");
        if (!Files.exists(openapi)) {
            openapi = Path.of("backend-api/openapi/openapi.yaml");
        }
        String yaml = Files.readString(openapi, StandardCharsets.UTF_8);
        assertThat(queryDateTimeParameters(yaml, "/api/v1/payments/date"))
                .as("payment range parameters declared as a moment in time")
                .isEmpty();
    }

    @Test
    @DisplayName("aDateQueryParameterDeclaredAsAMomentIsNamed")
    void aDateQueryParameterDeclaredAsAMomentIsNamed() {
        String sample = """
                  /api/v1/payments/date:
                    get:
                      parameters:
                      - in: query
                        name: startDate
                        schema:
                          format: date-time
                          type: string
                      - in: query
                        name: endDate
                        schema:
                          format: date
                          type: string
                """;
        assertThat(queryDateTimeParameters(sample, "/api/v1/payments/date"))
                .containsExactly("/api/v1/payments/date.startDate");
    }

    @Test
    @DisplayName("aDateTimeFieldOutsideTheListIsNamed")
    void aDateTimeFieldOutsideTheListIsNamed() {
        String sample = """
                components:
                  schemas:
                    SampleDeed:
                      properties:
                        deedDate:
                          format: date-time
                          type: string
                    DtoAuditRecord:
                      properties:
                        date:
                          format: date-time
                          type: string
                """;
        Set<String> found = schemaDateTimeFields(sample);
        Set<String> unexpected = new TreeSet<>(found);
        unexpected.removeAll(ALLOWED_DATE_TIME);
        assertThat(unexpected).containsExactly("SampleDeed.deedDate");
    }

    static List<Class<?>> productionEntities() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.licensis.notaire");
        List<Class<?>> entities = new ArrayList<>();
        for (JavaClass type : classes) {
            if (!type.isAnnotatedWith(jakarta.persistence.Entity.class) || type.isAnonymousClass()) {
                continue;
            }
            try {
                entities.add(Class.forName(type.getName()));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(type.getName(), e);
            }
        }
        return entities;
    }

    /**
     * Date-like fields that are a moment in time. Instant stays: login locks,
     * revoked tokens and rate windows are real moments, not calendar days.
     * Only AuditRecord.date may stay a java.util.Date.
     */
    static List<String> entityDateOffenders(List<Class<?>> types) {
        List<String> offenders = new ArrayList<>();
        for (Class<?> type : types) {
            for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    if (!isMomentDate(field.getType())) {
                        continue;
                    }
                    if (AuditRecord.class.equals(current) && "date".equals(field.getName())) {
                        continue;
                    }
                    offenders.add(type.getSimpleName() + "." + field.getName());
                }
            }
        }
        offenders.sort(String::compareTo);
        return offenders;
    }

    static boolean isMomentDate(Class<?> type) {
        return Date.class.isAssignableFrom(type) || Calendar.class.isAssignableFrom(type);
    }

    static List<String> mappedDateOffenders(List<MappedDate> fields) {
        List<String> offenders = new ArrayList<>();
        for (MappedDate mapped : fields) {
            try {
                Field field = mapped.type().getDeclaredField(mapped.field());
                if (!LocalDate.class.equals(field.getType())) {
                    offenders.add(mapped.column());
                }
            } catch (NoSuchFieldException e) {
                offenders.add(mapped.column());
            }
        }
        return offenders;
    }

    static Set<String> schemaDateTimeFields(String yaml) {
        Set<String> found = new TreeSet<>();
        String schema = null;
        String property = null;
        boolean inSchemas = false;
        for (String raw : yaml.split("\n")) {
            String line = raw.replace("\t", "    ");
            if (line.matches("  schemas:\\s*")) {
                inSchemas = true;
                continue;
            }
            if (inSchemas && line.matches("  [A-Za-z].*") && !line.startsWith("    ")) {
                inSchemas = false;
            }
            if (!inSchemas) {
                continue;
            }
            Matcher schemaMatch = Pattern.compile("^    ([A-Za-z0-9]+):\\s*$").matcher(line);
            if (schemaMatch.matches()) {
                schema = schemaMatch.group(1);
                property = null;
                continue;
            }
            Matcher propertyMatch = Pattern.compile("^        ([A-Za-z0-9]+):\\s*$").matcher(line);
            if (propertyMatch.matches()) {
                property = propertyMatch.group(1);
                continue;
            }
            if (schema != null && property != null && line.trim().equals("format: date-time")) {
                found.add(schema + "." + property);
            }
        }
        return found;
    }

    /** Query parameters of one path whose schema is still a moment in time. */
    static Set<String> queryDateTimeParameters(String yaml, String path) {
        Set<String> found = new TreeSet<>();
        boolean inPath = false;
        String parameter = null;
        for (String raw : yaml.split("\n")) {
            String line = raw.replace("\t", "    ");
            if (line.matches("  /[^:]+:\\s*")) {
                inPath = line.trim().equals(path + ":");
                parameter = null;
                continue;
            }
            if (!inPath) {
                continue;
            }
            Matcher nameMatch = Pattern.compile("^\\s+name: ([A-Za-z0-9]+)\\s*$").matcher(line);
            if (nameMatch.matches()) {
                parameter = nameMatch.group(1);
                continue;
            }
            if (parameter != null && line.trim().equals("format: date-time")) {
                found.add(path + "." + parameter);
            }
        }
        return found;
    }

    record MappedDate(Class<?> type, String field, String column) {}

    static final class BadDateSample {
        @SuppressWarnings("unused")
        java.util.Date deedDate;
    }

    /** Not one of the 23 mapped DATE columns: a new entity date declared as Date. */
    static final class OutsideListDateSample {
        @SuppressWarnings("unused")
        java.util.Date deedDate;
    }
}
