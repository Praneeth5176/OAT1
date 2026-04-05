package com.example.demo.workflow;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalWorkflowRepository extends JpaRepository<ApprovalWorkflowEntity, String> {
}
