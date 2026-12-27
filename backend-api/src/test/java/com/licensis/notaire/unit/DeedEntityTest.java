package com.licensis.notaire.unit;

import com.licensis.notaire.adapter.out.persistence.deed.DeedLegacyMapper;
import com.licensis.notaire.business.BusinessConstants;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.Folio;
import com.licensis.notaire.business.Testimony;
import com.licensis.notaire.business.Procedure;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import com.licensis.notaire.testing.RequirementCoverage;

@RequirementCoverage({"CU05", "CU06", "CU52", "CU62"})
@DisplayName("Deed Entity Tests")
class DeedEntityTest {

    @Nested
    @DisplayName("CU05 - Prepare deed - Unit Tests")
    class PrepareDeedTests {

        @Test
        @DisplayName("Should create deed with required fields")
        void shouldCreateDeedWithRequiredFields() {
            Deed deed = new Deed();
            deed.setIdDeed(1);
            deed.setNumber(1001);
            deed.setDateDeedrecording(LocalDate.now());
            deed.setBody("Sale deed");
            deed.setStatus("signed");

            assertThat(deed.getNumber()).isEqualTo(1001);
            assertThat(deed.getBody()).isEqualTo("Sale deed");
            assertThat(deed.getStatus()).isEqualTo("signed");
        }

        @Test
        @DisplayName("Should set deed states")
        void shouldSetDeedStates() {
            Deed deed = new Deed();

            deed.setStatus("signed");
            assertThat(deed.getStatus()).isEqualTo("signed");

            deed.setStatus("unsigned");
            assertThat(deed.getStatus()).isEqualTo("unsigned");

            deed.setStatus("voided");
            assertThat(deed.getStatus()).isEqualTo("voided");

            deed.setStatus("not_passed");
            assertThat(deed.getStatus()).isEqualTo("not_passed");
        }

        @Test
        @DisplayName("Should implement equals based on id")
        void shouldImplementEqualsBasedOnId() {
            Deed e1 = new Deed(1);
            Deed e2 = new Deed(1);
            Deed e3 = new Deed(2);

            assertThat(e1).isEqualTo(e2);
            assertThat(e1).isNotEqualTo(e3);
        }

        @Test
        @DisplayName("Should have the unsigned status as default")
        void shouldHaveUnsignedAsDefaultStatus() {
            Deed deed = new Deed();

            assertThat(deed.getStatus()).isEqualTo(BusinessConstants.DeedUnsigned);
        }

        @Test
        @DisplayName("Should initialize with full constructor")
        void shouldInitializeWithFullConstructor() {
            LocalDate date = LocalDate.now();
            Deed deed = new Deed(7, 2025007, date, "Notarial body", "FIRMADA");

            assertThat(deed.getIdDeed()).isEqualTo(7);
            assertThat(deed.getNumber()).isEqualTo(2025007);
            assertThat(deed.getDateDeedrecording()).isEqualTo(date);
            assertThat(deed.getBody()).isEqualTo("Notarial body");
            assertThat(deed.getStatus()).isEqualTo("FIRMADA");
        }
    }

    @Nested
    @DisplayName("Field getters and setters")
    class FieldTests {

        @Test
        @DisplayName("Should set and get registrationEntryNumber")
        void shouldSetAndGetRegistrationEntryNumber() {
            Deed deed = new Deed();
            deed.setRegistrationEntryNumber("MAT-2025-001");

            assertThat(deed.getRegistrationEntryNumber()).isEqualTo("MAT-2025-001");
        }

        @Test
        @DisplayName("Should set and get dateRegistration")
        void shouldSetAndGetDateRegistration() {
            LocalDate date = LocalDate.now();
            Deed deed = new Deed();
            deed.setDateRegistration(date);

            assertThat(deed.getDateRegistration()).isEqualTo(date);
        }

        @Test
        @DisplayName("Should set and get notes")
        void shouldSetAndGetNotes() {
            Deed deed = new Deed();
            deed.setNotes("Pending signature");

            assertThat(deed.getNotes()).isEqualTo("Pending signature");
        }

        @Test
        @DisplayName("Should set and get version")
        void shouldSetAndGetVersion() {
            Deed deed = new Deed();
            deed.setVersion(4);

            assertThat(deed.getVersion()).isEqualTo(4);
        }

        @Test
        @DisplayName("Should set and get folio list")
        void shouldSetAndGetFolioList() {
            List<Folio> folios = new ArrayList<>();
            folios.add(new Folio());

            Deed deed = new Deed();
            deed.setFolioList(folios);

            assertThat(deed.getFolioList()).hasSize(1);
        }

        @Test
        @DisplayName("Should set and get procedure list")
        void shouldSetAndGetProcedureList() {
            List<Procedure> procedures = new ArrayList<>();
            procedures.add(new Procedure(1));

            Deed deed = new Deed();
            deed.setProcedureList(procedures);

            assertThat(deed.getProcedureList()).hasSize(1);
        }

        @Test
        @DisplayName("Should set and get testimony list")
        void shouldSetAndGetTestimonyList() {
            List<Testimony> testimonies = new ArrayList<>();
            testimonies.add(new Testimony());

            Deed deed = new Deed();
            deed.setTestimonyList(testimonies);

            assertThat(deed.getTestimonyList()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Equality and identity")
    class EqualityTests {

        @Test
        @DisplayName("Should not be equal to null")
        void shouldNotBeEqualToNull() {
            Deed deed = new Deed(1);

            assertThat(deed).isNotEqualTo(null);
        }

        @Test
        @DisplayName("Should not be equal to different type")
        void shouldNotBeEqualToDifferentType() {
            Deed deed = new Deed(1);

            assertThat(deed).isNotEqualTo("string");
        }

        @Test
        @DisplayName("hashCode should be zero when ID is null")
        void hashCodeShouldBeZeroWhenIdIsNull() {
            Deed deed = new Deed();

            assertThat(deed.hashCode()).isEqualTo(0);
        }

        @Test
        @DisplayName("hashCode should be consistent with equals")
        void hashCodeShouldBeConsistentWithEquals() {
            Deed e1 = new Deed(3);
            Deed e2 = new Deed(3);

            assertThat(e1.hashCode()).isEqualTo(e2.hashCode());
        }

        @Test
        @DisplayName("toString should include ID")
        void toStringShouldIncludeId() {
            Deed deed = new Deed(42);

            assertThat(deed.toString()).contains("42");
        }
    }

    @Nested
    @DisplayName("setAttributes branches")
    class SetAttributesTests {

    }

    @Nested
    @DisplayName("getDto branches")
    class GetDtoTests {

        @Test
        @DisplayName("getDto with null folioList returns empty folios from DTO")
        void getDtoWithNullFolioListReturnsFoliosEmpty() {
            Deed e = new Deed(1);
            e.setNumber(42);
            // folioList is null by default → getDto sets folios null on DTO, but DtoDeed.getFolios() returns new ArrayList<>()
            var dto = DeedLegacyMapper.toDto(e);
            assertThat(dto.getFolios()).isNotNull().isEmpty();
        }

        @Test
        @DisplayName("getDto with empty folioList returns empty folios from DTO")
        void getDtoWithEmptyFolioListReturnsFoliosEmpty() {
            Deed e = new Deed(1);
            e.setNumber(42);
            e.setFolioList(new ArrayList<>());
            var dto = DeedLegacyMapper.toDto(e);
            assertThat(dto.getFolios()).isNotNull().isEmpty();
        }

        @Test
        @DisplayName("getDto with null procedureList returns empty procedures")
        void getDtoWithNullProcedureListReturnsProceduresEmpty() {
            Deed e = new Deed(1);
            e.setNumber(42);
            var dto = DeedLegacyMapper.toDto(e);
            // procedureList null → setProcedures(null) → dto.getProcedures() is null
            assertThat(dto.getProcedures()).isNull();
        }

        @Test
        @DisplayName("getDto with empty procedureList returns null procedures")
        void getDtoWithEmptyProcedureListReturnsProceduresNull() {
            Deed e = new Deed(1);
            e.setNumber(42);
            e.setProcedureList(new ArrayList<>());
            var dto = DeedLegacyMapper.toDto(e);
            assertThat(dto.getProcedures()).isNull();
        }

        @Test
        @DisplayName("getDto maps basic fields correctly")
        void getDtoMapsBasicFields() {
            Deed e = new Deed(5);
            e.setNumber(3001);
            e.setBody("Test deed");
            var dto = DeedLegacyMapper.toDto(e);
            assertThat(dto.getIdDeed()).isEqualTo(5);
            assertThat(dto.getNumber()).isEqualTo(3001);
            assertThat(dto.getBody()).isEqualTo("Test deed");
        }
    }
}
