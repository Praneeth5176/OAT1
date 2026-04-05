package com.example.demo.workflow;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "approval_actions")
public class ApprovalActionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "action_id", nullable = false)
    private Long id;

    @Column(name = "workflow_id", nullable = false, length = 64)
    private String workflowId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", referencedColumnName = "workflow_id", insertable = false, updatable = false)
    private ApprovalWorkflowEntity workflow;

    @Column(name = "approver", nullable = false, length = 255)
    private String approver;

    @Column(name = "approver_principal_id", length = 64)
    private String approverPrincipalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_principal_id", referencedColumnName = "principal_id", insertable = false, updatable = false)
    private com.example.demo.shared.PrincipalEntity approverPrincipal;

    @Column(name = "role", nullable = false, length = 128)
    private String role;

    @Column(name = "approved_at", nullable = false)
    private Instant approvedAt;

    @Column(name = "comment", length = 1024)
    private String comment;

    protected ApprovalActionEntity() {
    }

    public ApprovalActionEntity(String workflowId, String approver, String approverPrincipalId, String role, Instant approvedAt, String comment) {
        this.workflowId = workflowId;
        this.approver = approver;
        this.approverPrincipalId = approverPrincipalId;
        this.role = role;
        this.approvedAt = approvedAt;
        this.comment = comment;
    }

    public Long getId() {
        return id;
    }

    public String getWorkflowId() {
        return workflowId;
    }

    public ApprovalWorkflowEntity getWorkflow() {
        return workflow;
    }

    public String getApprover() {
        return approver;
    }

    public String getApproverPrincipalId() {
        return approverPrincipalId;
    }

    public String getRole() {
        return role;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public String getComment() {
        return comment;
    }
}
