package com.licensis.notaire.adapter.out.persistence.workflow;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, Integer> {

    List<WorkflowDefinition> findByActive(boolean active);

    boolean existsByName(String name);
}
