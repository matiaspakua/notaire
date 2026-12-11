package com.licensis.notaire.adapter.out.persistence.procedure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProcedureTypeRepository extends JpaRepository<ProcedureType, Integer> {

    Optional<ProcedureType> findByName(String name);

    /** Names are unique by service rule, not by constraint; tolerate legacy duplicates. */
    Optional<ProcedureType> findFirstByNameOrderByIdProcedureTypeAsc(String name);

    boolean existsByName(String name);

    List<ProcedureType> findByNameContaining(String name);
}
