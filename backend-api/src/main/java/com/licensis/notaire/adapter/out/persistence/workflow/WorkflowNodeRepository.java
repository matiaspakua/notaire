package com.licensis.notaire.adapter.out.persistence.workflow;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkflowNodeRepository extends JpaRepository<WorkflowNode, Integer> {

    List<WorkflowNode> findByWorkflowDefinitionId(Integer workflowDefinitionId);

    List<WorkflowNode> findByWorkflowDefinitionIdAndType(Integer workflowDefinitionId, WorkflowNodeType type);
}
