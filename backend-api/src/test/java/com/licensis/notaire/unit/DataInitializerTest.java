package com.licensis.notaire.unit;

import com.licensis.notaire.config.DataInitializer;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.adapter.out.persistence.identification.IdentificationType;
import com.licensis.notaire.business.User;
import com.licensis.notaire.repository.PersonRepository;
import com.licensis.notaire.adapter.out.persistence.identification.IdentificationTypeRepository;
import com.licensis.notaire.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DataInitializer — default admin user")
class DataInitializerTest {

    private static final String BCRYPT_ADMIN = "$2a$12$stub.bcrypt.hash.for.admin.password";

    @Mock
    private UserRepository userRepository;
    @Mock
    private PersonRepository personRepository;
    @Mock
    private IdentificationTypeRepository identificationTypeRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private DataInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        dataInitializer = new DataInitializer(
                userRepository, personRepository, identificationTypeRepository, passwordEncoder);
        ReflectionTestUtils.setField(dataInitializer, "adminUsername", "admin");
        ReflectionTestUtils.setField(dataInitializer, "adminPassword", "admin");
        ReflectionTestUtils.setField(dataInitializer, "environment", "development");
    }

    @Test
    @DisplayName("Should not modify an already-existing admin user (issue #553)")
    void shouldNotModifyExistingAdminUser() {
        User existing = new User();
        existing.setName("admin");
        existing.setPassword("hash-already-rotated-by-the-operator");
        existing.setStatus(false);
        when(userRepository.findByName("admin")).thenReturn(Optional.of(existing));

        dataInitializer.run(null);

        verify(userRepository, never()).save(any());
        verify(personRepository, never()).save(any());
        assertThat(existing.getPassword()).isEqualTo("hash-already-rotated-by-the-operator");
        assertThat(existing.getStatus()).isFalse();
    }

    @Test
    @DisplayName("Should create admin user with BCrypt password when none exists")
    void shouldCreateAdminUserWhenNoneExists() {
        when(userRepository.findByName("admin")).thenReturn(Optional.empty());
        IdentificationType type = new IdentificationType();
        type.setName("DNI");
        when(identificationTypeRepository.findAll()).thenReturn(List.of(type));
        when(passwordEncoder.encode("admin")).thenReturn(BCRYPT_ADMIN);

        dataInitializer.run(null);

        verify(personRepository).save(any(Person.class));
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User created = captor.getValue();
        assertThat(created.getName()).isEqualTo("admin");
        assertThat(created.getPassword()).isEqualTo(BCRYPT_ADMIN);
        assertThat(created.getStatus()).isTrue();
        assertThat(created.getFkIdPerson()).isNotNull();
    }

    @Test
    @DisplayName("Should seed the administrator person with an English last name")
    void shouldSeedAdministratorPersonInEnglish() {
        when(userRepository.findByName("admin")).thenReturn(Optional.empty());
        IdentificationType type = new IdentificationType();
        type.setName("DNI");
        when(identificationTypeRepository.findAll()).thenReturn(List.of(type));
        when(passwordEncoder.encode("admin")).thenReturn(BCRYPT_ADMIN);

        dataInitializer.run(null);

        ArgumentCaptor<Person> personCaptor = ArgumentCaptor.forClass(Person.class);
        verify(personRepository).save(personCaptor.capture());
        Person created = personCaptor.getValue();
        assertThat(created.getFirstName()).isEqualTo("Admin");
        assertThat(created.getLastName()).isEqualTo("System");
        assertThat(created.getIdentificationNumber()).isEqualTo("00000000");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getName()).isEqualTo("admin");
        assertThat(userCaptor.getValue().getType()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Should seed the configured username/password, not hardcoded literals (issue #651)")
    void shouldUseConfiguredAdminCredentials() {
        ReflectionTestUtils.setField(dataInitializer, "adminUsername", "custom-admin");
        ReflectionTestUtils.setField(dataInitializer, "adminPassword", "custom-pass");
        when(userRepository.findByName("custom-admin")).thenReturn(Optional.empty());
        IdentificationType type = new IdentificationType();
        type.setName("DNI");
        when(identificationTypeRepository.findAll()).thenReturn(List.of(type));
        when(passwordEncoder.encode("custom-pass")).thenReturn(BCRYPT_ADMIN);

        dataInitializer.run(null);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("custom-admin");
        assertThat(captor.getValue().getPassword()).isEqualTo(BCRYPT_ADMIN);
    }

    @Test
    @DisplayName("Should not propagate exceptions when persistence fails")
    void shouldNotPropagateExceptionsWhenPersistenceFails() {
        when(userRepository.findByName("admin")).thenThrow(new RuntimeException("DB down"));

        // Must not throw — startup should never be blocked by the seeder.
        dataInitializer.run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should skip the seed outside dev/test when the password is the known default (issue #1249)")
    void shouldSkipSeedOutsideDevWhenPasswordIsDefault() {
        ReflectionTestUtils.setField(dataInitializer, "environment", "staging");

        dataInitializer.run(null);

        verify(userRepository, never()).findByName(any());
        verify(userRepository, never()).save(any());
        verify(personRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should skip the seed outside dev/test when the password is blank (issue #1249)")
    void shouldSkipSeedOutsideDevWhenPasswordIsBlank() {
        ReflectionTestUtils.setField(dataInitializer, "environment", "production");
        ReflectionTestUtils.setField(dataInitializer, "adminPassword", " ");

        dataInitializer.run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should seed outside dev/test when a non-default password is configured (issue #1249)")
    void shouldSeedOutsideDevWhenPasswordIsCustom() {
        ReflectionTestUtils.setField(dataInitializer, "environment", "staging");
        ReflectionTestUtils.setField(dataInitializer, "adminPassword", "S3cure-Rotated!");
        when(userRepository.findByName("admin")).thenReturn(Optional.empty());
        IdentificationType type = new IdentificationType();
        type.setName("DNI");
        when(identificationTypeRepository.findAll()).thenReturn(List.of(type));
        when(passwordEncoder.encode("S3cure-Rotated!")).thenReturn(BCRYPT_ADMIN);

        dataInitializer.run(null);

        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should keep seeding the default password in the test profile (issue #1249)")
    void shouldSeedDefaultPasswordInTestEnvironment() {
        ReflectionTestUtils.setField(dataInitializer, "environment", "test");
        when(userRepository.findByName("admin")).thenReturn(Optional.empty());
        IdentificationType type = new IdentificationType();
        type.setName("DNI");
        when(identificationTypeRepository.findAll()).thenReturn(List.of(type));
        when(passwordEncoder.encode("admin")).thenReturn(BCRYPT_ADMIN);

        dataInitializer.run(null);

        verify(userRepository).save(any(User.class));
    }
}
