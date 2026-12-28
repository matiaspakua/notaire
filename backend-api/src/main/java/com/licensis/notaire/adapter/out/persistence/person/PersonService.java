package com.licensis.notaire.adapter.out.persistence.person;

import com.licensis.notaire.exception.DuplicatePersonException;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.repository.PersonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Person persistence helper (CU17/CU18). Outbound adapter helper (issue #1881).
 */
@Service
@Transactional
public class PersonService {

    private static final Logger logger = LoggerFactory.getLogger(PersonService.class);

    private final PersonRepository personRepository;

    public PersonService(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    @Transactional(readOnly = true)
    public List<Person> findAll() {
        logger.debug("Finding all people");
        return personRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<Person> findAll(Pageable pageable) {
        logger.debug("Finding people page {}", pageable);
        return personRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Optional<Person> findById(Integer id) {
        logger.debug("Finding person by id: {}", id);
        return personRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Integer> budgetIdsOf(Integer personId) {
        List<Integer> ids = personRepository.findBudgetIdsByPersonId(personId);
        return ids == null ? List.of() : ids;
    }

    public Person save(Person entity) {
        rejectDuplicateDocument(entity);
        logger.info("Saving person: {} {}", entity.getFirstName(), entity.getLastName());
        try {
            return personRepository.save(entity);
        } catch (DataIntegrityViolationException ex) {
            throw duplicateFromIntegrityViolation(entity, ex);
        }
    }

    private void rejectDuplicateDocument(Person entity) {
        findConflictingPerson(entity).ifPresent(existing -> {
            throw new DuplicatePersonException(
                    "A person is already registered with document " + entity.getIdentificationNumber(),
                    existing.getPersonId());
        });
    }

    private DuplicatePersonException duplicateFromIntegrityViolation(
            Person entity, DataIntegrityViolationException ex) {
        return findConflictingPerson(entity)
                .map(existing -> new DuplicatePersonException(
                        "A person is already registered with document " + entity.getIdentificationNumber(),
                        existing.getPersonId()))
                .orElseThrow(() -> ex);
    }

    private Optional<Person> findConflictingPerson(Person entity) {
        return personRepository.findByIdentificationNumber(entity.getIdentificationNumber())
                .filter(existing -> isSameIdentificationType(existing, entity))
                .filter(existing -> !existing.getPersonId().equals(entity.getPersonId()));
    }

    private boolean isSameIdentificationType(Person a, Person b) {
        return a.getFkIdIdentificationType() != null && b.getFkIdIdentificationType() != null
                && a.getFkIdIdentificationType().getIdIdentificationType()
                        .equals(b.getFkIdIdentificationType().getIdIdentificationType());
    }

    public void deleteById(Integer id) {
        logger.info("Deleting person with id: {}", id);
        personRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Person> search(String firstName, String lastName, String identificationNumber,
                                 Integer idIdentificationType, Boolean isClient) {
        logger.debug("Searching people with filters - firstName: {}, lastName: {}, identificationNumber: {}, "
                + "idIdentificationType: {}, isClient: {}", firstName, lastName, identificationNumber,
                idIdentificationType, isClient);

        List<Person> results = new ArrayList<>();

        if (identificationNumber != null && !identificationNumber.isBlank()) {
            Optional<Person> person = personRepository.findByIdentificationNumber(identificationNumber);
            person.ifPresent(results::add);
            return results;
        }

        if (firstName != null && !firstName.isBlank() && lastName != null && !lastName.isBlank()) {
            return personRepository.findByNameAndLastNameContainingIgnoreCase(firstName, lastName);
        }

        if (firstName != null && !firstName.isBlank()) {
            results.addAll(personRepository.findByNameContainingIgnoreCase(firstName));
        }

        if (lastName != null && !lastName.isBlank()) {
            results.addAll(personRepository.findByLastNameContainingIgnoreCase(lastName));
        }

        if (idIdentificationType != null) {
            results.addAll(personRepository.findByFkIdIdentificationTypeIdIdentificationType(idIdentificationType));
        }

        if (isClient != null) {
            results.addAll(personRepository.findByIsClient(isClient));
        }

        return results.stream().distinct().toList();
    }
}
