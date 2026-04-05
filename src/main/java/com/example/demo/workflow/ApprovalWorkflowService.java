package com.example.demo.workflow;

import com.example.demo.audit.AuditLogService;
import com.example.demo.shared.PrincipalEntity;
import com.example.demo.shared.PrincipalService;
import com.example.demo.shared.IdFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Manages approval workflows used by CA, CLM, and KMS operations in the portal.
 *
 * <p>The current implementation persists workflow state but still keeps completion callbacks
 * in-memory, which is acceptable for the MVP/demo path but not restart-safe.
 */
@Service
public class ApprovalWorkflowService {

    private final IdFactory idFactory;
    private final AuditLogService auditLogService;
    private final ApprovalWorkflowRepository approvalWorkflowRepository;
    private final ApprovalActionRepository approvalActionRepository;
    private final PrincipalService principalService;
    private final Map<String, Runnable> approvalCallbacks = new ConcurrentHashMap<>();

    public ApprovalWorkflowService(IdFactory idFactory,
                                   AuditLogService auditLogService,
                                   ApprovalWorkflowRepository approvalWorkflowRepository,
                                   ApprovalActionRepository approvalActionRepository,
                                   PrincipalService principalService) {
        this.idFactory = idFactory;
        this.auditLogService = auditLogService;
        this.approvalWorkflowRepository = approvalWorkflowRepository;
        this.approvalActionRepository = approvalActionRepository;
        this.principalService = principalService;
    }

    /**
     * Creates a workflow with explicit required roles and stores a callback to run after approval completion.
     */
    @Transactional
    public WorkflowView createWorkflow(
            String resourceType,
            String resourceId,
            String operation,
            int requiredApprovals,
            List<String> approverRoles,
            Runnable onApproved
    ) {
        String workflowId = idFactory.next("wf");
        ApprovalWorkflowEntity workflow = new ApprovalWorkflowEntity(
                workflowId,
                resourceType,
                resourceId,
                operation,
                requiredApprovals,
                approverRoles,
                "PENDING",
                Instant.now(),
                Instant.now().plus(24, ChronoUnit.HOURS),
                null,
                null,
                null,
                null
        );
        approvalWorkflowRepository.save(workflow);
        approvalCallbacks.put(workflowId, onApproved);
        auditLogService.append("SYSTEM", "WORKFLOW_CREATED", resourceType, resourceId, "workflowId=" + workflowId + ", operation=" + operation);
        return toView(workflow);
    }

    /**
     * Convenience helper for the most common dual-control workflow pattern used by the demo.
     */
    public WorkflowView createDualControlWorkflow(String resourceType, String resourceId, String operation, Runnable onApproved) {
        return createWorkflow(resourceType, resourceId, operation, 2, List.of("PKI_ADMIN", "SECURITY_OFFICER"), onApproved);
    }

    /**
     * Records one approval action and completes the workflow once the required number of approvals is reached.
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public WorkflowView approve(String workflowId, String approver, String role, String comment) {
        ApprovalWorkflowEntity workflow = requireWorkflow(workflowId);
        if (!"PENDING".equals(workflow.getStatus())) {
            return toView(workflow);
        }

        PrincipalEntity approverPrincipal = principalService.resolveOrCreate(approver);

        List<String> approverRoles = rolesOf(workflow);
        if (!approverRoles.contains(role)) {
            throw new IllegalArgumentException("Role " + role + " is not permitted for workflow " + workflowId);
        }

        List<ApprovalActionEntity> approvals = approvalActionRepository.findByWorkflowIdOrderByApprovedAtAscIdAsc(workflowId);
        boolean duplicate = approvals.stream().anyMatch(item -> approverPrincipal.getPrincipalId().equals(item.getApproverPrincipalId()));
        if (duplicate) {
            throw new IllegalArgumentException("Approver " + approver + " already approved workflow " + workflowId);
        }
        boolean duplicateRole = approvals.stream().anyMatch(item -> item.getRole().equals(role));
        if (duplicateRole) {
            throw new IllegalArgumentException("Role " + role + " already approved workflow " + workflowId + "; dual control requires distinct approver roles");
        }

        approvalActionRepository.save(new ApprovalActionEntity(workflowId, approver, approverPrincipal.getPrincipalId(), role, Instant.now(), comment));
        auditLogService.append(approver, "WORKFLOW_APPROVED", workflow.getResourceType(), workflow.getResourceId(), "workflowId=" + workflowId + ", role=" + role + ", comment=" + safe(comment));

        approvals = approvalActionRepository.findByWorkflowIdOrderByApprovedAtAscIdAsc(workflowId);
        if (approvals.size() >= workflow.getRequiredApprovals()) {
            Runnable callback = approvalCallbacks.get(workflowId);
            if (callback == null && !"BULK_OPERATION".equalsIgnoreCase(workflow.getResourceType())) {
                throw new IllegalStateException("Workflow callback is unavailable for " + workflowId + "; restart-safe execution is not implemented yet");
            }
            workflow.setStatus("APPROVED");
            workflow.setCompletedAt(Instant.now());
            approvalWorkflowRepository.save(workflow);
            if (callback != null) {
                callback.run();
            }
            approvalCallbacks.remove(workflowId);
            auditLogService.append("SYSTEM", "WORKFLOW_COMPLETED", workflow.getResourceType(), workflow.getResourceId(), "workflowId=" + workflowId);
        }

        return toView(workflow);
    }

    /**
     * Rejects a pending workflow and captures who rejected it and why.
     */
    @Transactional
    public WorkflowView reject(String workflowId, String approver, String role, String reason, String comment) {
        ApprovalWorkflowEntity workflow = requireWorkflow(workflowId);
        if (!"PENDING".equals(workflow.getStatus())) {
            return toView(workflow);
        }
        PrincipalEntity approverPrincipal = principalService.resolveOrCreate(approver);
        if (!rolesOf(workflow).contains(role)) {
            throw new IllegalArgumentException("Role " + role + " is not permitted for workflow " + workflowId);
        }

        workflow.setStatus("REJECTED");
        workflow.setCompletedAt(Instant.now());
        workflow.setRejectedBy(approver);
        workflow.setRejectedByPrincipalId(approverPrincipal.getPrincipalId());
        workflow.setRejectionReason(reason);
        approvalWorkflowRepository.save(workflow);
        approvalCallbacks.remove(workflowId);
        auditLogService.append(approver, "WORKFLOW_REJECTED", workflow.getResourceType(), workflow.getResourceId(), "workflowId=" + workflowId + ", role=" + role + ", reason=" + reason + ", comment=" + safe(comment));
        return toView(workflow);
    }

    public WorkflowView workflow(String workflowId) {
        return toView(requireWorkflow(workflowId));
    }

    public List<WorkflowView> pending() {
        return workflows("PENDING", null, null, null);
    }

    public List<WorkflowView> workflows(String status, String resourceType, String operation, String role) {
        return approvalWorkflowRepository.findAll().stream()
                .filter(workflow -> status == null || status.isBlank() || workflow.getStatus().equalsIgnoreCase(status))
                .filter(workflow -> resourceType == null || resourceType.isBlank() || workflow.getResourceType().equalsIgnoreCase(resourceType))
                .filter(workflow -> operation == null || operation.isBlank() || workflow.getOperation().equalsIgnoreCase(operation))
                .filter(workflow -> role == null || role.isBlank() || rolesOf(workflow).stream().anyMatch(item -> item.equalsIgnoreCase(role)))
                .sorted(Comparator.comparing(ApprovalWorkflowEntity::getCreatedAt).reversed())
                .map(this::toView)
                .toList();
    }

    /**
     * Returns dashboard-ready aggregate counts for the approval module.
     */
    public WorkflowSummaryResponse summary() {
        List<ApprovalWorkflowEntity> workflows = approvalWorkflowRepository.findAll();
        long pending = workflows.stream().filter(workflow -> "PENDING".equals(workflow.getStatus())).count();
        long approved = workflows.stream().filter(workflow -> "APPROVED".equals(workflow.getStatus())).count();
        long rejected = workflows.stream().filter(workflow -> "REJECTED".equals(workflow.getStatus())).count();
        long overdue = workflows.stream()
                .filter(workflow -> "PENDING".equals(workflow.getStatus()))
                .filter(workflow -> workflow.getSlaAt() != null && workflow.getSlaAt().isBefore(Instant.now()))
                .count();
        Map<String, Long> byResource = workflows.stream()
                .collect(Collectors.groupingBy(ApprovalWorkflowEntity::getResourceType, Collectors.counting()));
        return new WorkflowSummaryResponse(
                workflows.size(),
                pending,
                approved,
                rejected,
                overdue,
                byResource.getOrDefault("CA", 0L),
                byResource.getOrDefault("CERTIFICATE", 0L),
                byResource.getOrDefault("KMS_KEY", 0L),
                byResource.getOrDefault("KMS_POLICY", 0L),
                byResource.getOrDefault("BULK_OPERATION", 0L)
        );
    }

    private ApprovalWorkflowEntity requireWorkflow(String workflowId) {
        return approvalWorkflowRepository.findById(workflowId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown workflow: " + workflowId));
    }

    private WorkflowView toView(ApprovalWorkflowEntity workflow) {
        List<ApprovalView> approvals = approvalActionRepository.findByWorkflowIdOrderByApprovedAtAscIdAsc(workflow.getWorkflowId()).stream()
                .map(entry -> new ApprovalView(entry.getApprover(), entry.getRole(), entry.getApprovedAt(), entry.getComment()))
                .toList();
        return new WorkflowView(
                workflow.getWorkflowId(),
                workflow.getResourceType(),
                workflow.getResourceId(),
                workflow.getOperation(),
                workflow.getRequiredApprovals(),
                rolesOf(workflow),
                approvals,
                workflow.getStatus(),
                workflow.getCreatedAt(),
                workflow.getSlaAt(),
                workflow.getCompletedAt(),
                workflow.getRejectedBy(),
                workflow.getRejectionReason(),
                approvals.size()
        );
    }

    private List<String> rolesOf(ApprovalWorkflowEntity workflow) {
        return workflow.getApproverRoles() == null ? List.of() : List.copyOf(workflow.getApproverRoles());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public record WorkflowView(
            String workflowId,
            String resourceType,
            String resourceId,
            String operation,
            int requiredApprovals,
            List<String> approverRoles,
            List<ApprovalView> approvals,
            String status,
            Instant createdAt,
            Instant slaAt,
            Instant completedAt,
            String rejectedBy,
            String rejectionReason,
            int approvalsReceived
    ) {
    }

    public record ApprovalView(String approver, String role, Instant approvedAt, String comment) {
    }

    public record WorkflowSummaryResponse(
            long totalWorkflows,
            long pending,
            long approved,
            long rejected,
            long overdue,
            long caWorkflows,
            long certificateWorkflows,
            long kmsKeyWorkflows,
            long kmsPolicyWorkflows,
            long bulkOperationWorkflows
    ) {
    }
}
