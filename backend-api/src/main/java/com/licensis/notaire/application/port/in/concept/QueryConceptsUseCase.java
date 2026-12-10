package com.licensis.notaire.application.port.in.concept;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.application.port.out.concept.ConceptOpsPort.InUseResult;
import com.licensis.notaire.domain.concept.ConceptView;

/**
 * Read-side inbound port for concepts (issue #1815).
 */
public interface QueryConceptsUseCase {

    List<ConceptView> findAll();

    List<ConceptView> searchByName(String name);

    Optional<ConceptView> findById(Integer id);

    InUseResult isInUse(Integer id);
}
