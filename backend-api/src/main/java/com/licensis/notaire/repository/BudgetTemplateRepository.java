package com.licensis.notaire.repository;

import com.licensis.notaire.business.BudgetTemplate;
import com.licensis.notaire.business.BudgetTemplatePK;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.business.Concept;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BudgetTemplateRepository extends JpaRepository<BudgetTemplate, BudgetTemplatePK> {

    List<BudgetTemplate> findByProcedureType(ProcedureType procedureType);

    List<BudgetTemplate> findByProcedureTypeIdProcedureType(Integer idProcedureType);

    List<BudgetTemplate> findByConcept(Concept concept);

    List<BudgetTemplate> findByConceptIdConcept(Integer idConcept);
}
