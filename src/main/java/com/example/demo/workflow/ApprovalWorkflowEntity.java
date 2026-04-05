package com.example.demo.workflow;

import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

@Entity
@Table(name = "approval_workflows")
public class ApprovalWorkflowEntity {

    @Id
    @Column(name = "workflow_id", nullable = false, length = 64)
    private String workflowId;

    @Column(name = "resource_type", nullable = false, length = 128)
    private String resourceType;

    @Column(name = "resource_id", nullable = false, length = 255)
    private String resourceId;

    @Column(name = "operation", nullable = false, length = 128)
    private String operation;

    @Column(name = "required_approvals", nullable = false)
    private int requiredApprovals;

    @Column(name = "approver_roles_csv", nullable = false, length = 512)
    private String approverRolesCsv;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "sla_at", nullable = false)
    private Instant slaAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "rejected_by", length = 255)
    private String rejectedBy;

    @Column(name = "rejected_by_principal_id", length = 64)
    private String rejectedByPrincipalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rejected_by_principal_id", referencedColumnName = "principal_id", insertable = false, updatable = false)
    private com.example.demo.shared.PrincipalEntity rejectedByPrincipal;

    @Column(name = "rejection_reason", length = 1024)
    private String rejectionReason;

    @OneToMany(mappedBy = "workflow")
    private List<ApprovalActionEntity> actions = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "approval_workflow_roles", joinColumns = @JoinColumn(name = "workflow_id"))
    @Column(name = "role_name", nullable = false, length = 128)
    private List<String> approverRoles = new ArrayList<>();

    protected ApprovalWorkflowEntity() {
    }

    public ApprovalWorkflowEntity(String workflowId,
                                  String resourceType,
                                  String resourceId,
                                  String operation,
                                  int requiredApprovals,
                                  List<String> approverRoles,
                                  String status,
                                  Instant createdAt,
                                  Instant slaAt,
                                  Instant completedAt,
                                  String rejectedBy,
                                  String rejectedByPrincipalId,
                                  String rejectionReason) {
        this.workflowId = workflowId;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.operation = operation;
        this.requiredApprovals = requiredApprovals;
        this.approverRoles = approverRoles == null ? new ArrayList<>() : new ArrayList<>(approverRoles);
        this.approverRolesCsv = toCsv(this.approverRoles);
        this.status = status;
        this.createdAt = createdAt;
        this.slaAt = slaAt;
        this.completedAt = completedAt;
        this.rejectedBy = rejectedBy;
        this.rejectedByPrincipalId = rejectedByPrincipalId;
        this.rejectionReason = rejectionReason;
    }

    public String getWorkflowId() {
        return workflowId;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getOperation() {
        return operation;
    }

    public int getRequiredApprovals() {
        return requiredApprovals;
    }

    public List<String> getApproverRoles() {
        return approverRoles;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSlaAt() {
        return slaAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public String getRejectedBy() {
        return rejectedBy;
    }

    public void setRejectedBy(String rejectedBy) {
        this.rejectedBy = rejectedBy;
    }

    public String getRejectedByPrincipalId() {
        return rejectedByPrincipalId;
    }

    public void setRejectedByPrincipalId(String rejectedByPrincipalId) {
        this.rejectedByPrincipalId = rejectedByPrincipalId;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public List<ApprovalActionEntity> getActions() {
        return actions;
    }

    @PrePersist
    @PreUpdate
    void syncApproverRolesCsv() {
        this.approverRolesCsv = toCsv(this.approverRoles);
    }

    private String toCsv(List<String> roles) {
        if (roles == null || roles.isEmpty()) {
            return "";
        }
        StringJoiner joiner = new StringJoiner(",");
        for (String role : roles) {
            if (role != null && !role.isBlank()) {
                joiner.add(role);
            }
        }
        return joiner.toString();
    }
}
