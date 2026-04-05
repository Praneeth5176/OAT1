package com.example.demo.workflow;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalActionRepository extends JpaRepository<ApprovalActionEntity, Long> {

    List<ApprovalActionEntity> findByWorkflowIdOrderByApprovedAtAscIdAsc(String workflowId);
}
