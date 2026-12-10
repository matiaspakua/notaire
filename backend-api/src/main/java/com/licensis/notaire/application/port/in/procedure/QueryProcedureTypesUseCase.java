package com.licensis.notaire.application.port.in.procedure;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.domain.procedure.ProcedureTypeView;

/**
 * Read-side inbound port for procedure types (issue #1791).
 */
public interface QueryProcedureTypesUseCase {

    List<ProcedureTypeView> findAll();

    List<ProcedureTypeView> searchByName(String name);

    Optional<ProcedureTypeView> findById(Integer id);

    Optional<Boolean> isInUse(Integer id);
}
