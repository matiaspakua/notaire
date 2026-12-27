package com.licensis.notaire.adapter.out.persistence.substitution;

import com.licensis.notaire.business.Substitution;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.repository.SubstitutionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class SubstitutionService {

    private static final Logger logger = LoggerFactory.getLogger(SubstitutionService.class);

    private final SubstitutionRepository repository;

    public SubstitutionService(SubstitutionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Substitution> findAll() {
        logger.debug("Finding all substitutions");
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Substitution> findById(Integer id) {
        logger.debug("Finding substitution by id: {}", id);
        return repository.findById(id);
    }

    @Transactional
    public Substitution save(Substitution substitution) {
        logger.debug("Saving substitution: {}", substitution);
        return repository.save(substitution);
    }

    @Transactional
    public void deleteById(Integer id) {
        logger.debug("Deleting substitution by id: {}", id);
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Integer id) {
        logger.debug("Checking if substitution exists by id: {}", id);
        return repository.existsById(id);
    }

    @Transactional(readOnly = true)
    public List<Substitution> findByFkIdSubstitute(Person substitute) {
        logger.debug("Finding substitutions by substitute: {}", substitute);
        return repository.findByFkIdSubstitute(substitute);
    }

    @Transactional(readOnly = true)
    public List<Substitution> findByFkIdSubstituteIdPerson(Integer substituteId) {
        logger.debug("Finding substitutions by substitute id: {}", substituteId);
        return repository.findByFkIdSubstituteIdPerson(substituteId);
    }

    @Transactional(readOnly = true)
    public List<Substitution> findByFkIdSubstituted(Person substituted) {
        logger.debug("Finding substitutions by substituted: {}", substituted);
        return repository.findByFkIdSubstituted(substituted);
    }

    @Transactional(readOnly = true)
    public List<Substitution> findByFkIdSubstitutedIdPerson(Integer substitutedId) {
        logger.debug("Finding substitutions by substituted id: {}", substitutedId);
        return repository.findByFkIdSubstitutedIdPerson(substitutedId);
    }

    @Transactional(readOnly = true)
    public List<Substitution> findByDateStartBeforeAndDateEndAfter(LocalDate date) {
        logger.debug("Finding substitutions by date: {}", date);
        return repository.findByDateStartBeforeAndDateEndAfter(date);
    }

    @Transactional(readOnly = true)
    public List<Substitution> findByFkIdSubstitutedIdPersonAndDateStartLessThanEqualAndDateEndGreaterThanEqual(
            Integer substitutedId, LocalDate dateStart, LocalDate dateEnd) {
        logger.debug(
                "Finding substitutions by substituted id={} and date range start={} end={}",
                substitutedId, dateStart, dateEnd);
        return repository.findByFkIdSubstitutedIdPersonAndDateStartLessThanEqualAndDateEndGreaterThanEqual(
                substitutedId, dateStart, dateEnd);
    }
}
