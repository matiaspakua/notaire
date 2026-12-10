package com.licensis.notaire.application.port.in.concept;

import com.licensis.notaire.application.port.out.concept.ConceptOpsPort.DeleteResult;
import com.licensis.notaire.application.port.out.concept.ConceptOpsPort.SaveResult;
import com.licensis.notaire.domain.concept.ConceptView;

/**
 * Write-side inbound port for concepts (issue #1815).
 */
public interface ManageConceptsUseCase {

    SaveResult create(ConceptView dto);

    SaveResult update(Integer id, ConceptView dto);

    DeleteResult delete(Integer id);
}
