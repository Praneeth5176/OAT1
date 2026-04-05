package com.example.demo.workflow;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/ui/approval-workflows")
public class ApprovalWorkflowController {

    private final ApprovalWorkflowService approvalWorkflowService;

    public ApprovalWorkflowController(ApprovalWorkflowService approvalWorkflowService) {
        this.approvalWorkflowService = approvalWorkflowService;
    }

    @GetMapping("/summary")
    public ApprovalWorkflowService.WorkflowSummaryResponse summary() {
        return approvalWorkflowService.summary();
    }

    @GetMapping
    public List<ApprovalWorkflowService.WorkflowView> workflows(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String operation,
            @RequestParam(required = false) String role
    ) {
        return approvalWorkflowService.workflows(status, resourceType, operation, role);
    }

    @GetMapping("/pending")
    public List<ApprovalWorkflowService.WorkflowView> pending() {
        return approvalWorkflowService.pending();
    }

    @GetMapping("/{id}")
    public ApprovalWorkflowService.WorkflowView workflow(@PathVariable String id) {
        return approvalWorkflowService.workflow(id);
    }

    @PostMapping("/{id}/approve")
    public ApprovalWorkflowService.WorkflowView approve(@PathVariable String id, @Valid @RequestBody WorkflowApprovalRequest request) {
        return approvalWorkflowService.approve(id, request.approver(), request.role(), request.comment());
    }

    @PostMapping("/{id}/reject")
    public ApprovalWorkflowService.WorkflowView reject(@PathVariable String id, @Valid @RequestBody WorkflowRejectionRequest request) {
        return approvalWorkflowService.reject(id, request.approver(), request.role(), request.reason(), request.comment());
    }

    @GetMapping("/types")
    public List<ApprovalTypeResponse> approvalTypes() {
        return List.of(
                new ApprovalTypeResponse("CA_CREATION", "CA", "Create root or issuing CA", true),
                new ApprovalTypeResponse("POLICY_CHANGE", "KMS_POLICY", "Activate or change KMS policy", true),
                new ApprovalTypeResponse("REVOCATION", "CERTIFICATE", "Revoke critical certificates", true),
                new ApprovalTypeResponse("BULK_OPERATION", "BULK_OPERATION", "Approve sensitive bulk operations", true)
        );
    }

    @PostMapping("/bulk")
    public ApprovalWorkflowService.WorkflowView createBulkWorkflow(@Valid @RequestBody BulkApprovalRequest request) {
        return approvalWorkflowService.createDualControlWorkflow(
                "BULK_OPERATION",
                request.operationId(),
                request.operationType(),
                () -> { }
        );
    }
}

@RestController
@RequestMapping("/ui/approvals")
class ApprovalAliasController {

    private final ApprovalWorkflowService approvalWorkflowService;

    ApprovalAliasController(ApprovalWorkflowService approvalWorkflowService) {
        this.approvalWorkflowService = approvalWorkflowService;
    }

    @PostMapping("/{id}/approve")
    public ApprovalWorkflowService.WorkflowView approve(@PathVariable String id, @Valid @RequestBody WorkflowApprovalRequest request) {
        return approvalWorkflowService.approve(id, request.approver(), request.role(), request.comment());
    }

    @PostMapping("/{id}/reject")
    public ApprovalWorkflowService.WorkflowView reject(@PathVariable String id, @Valid @RequestBody WorkflowRejectionRequest request) {
        return approvalWorkflowService.reject(id, request.approver(), request.role(), request.reason(), request.comment());
    }

    @GetMapping("/{id}")
    public ApprovalWorkflowService.WorkflowView workflow(@PathVariable String id) {
        return approvalWorkflowService.workflow(id);
    }
}

record WorkflowApprovalRequest(@NotBlank String approver, @NotBlank String role, String comment) {
}

record WorkflowRejectionRequest(
        @NotBlank String approver,
        @NotBlank String role,
        @NotBlank String reason,
        String comment
) {
}

record ApprovalTypeResponse(
        String type,
        String resourceType,
        String description,
        boolean dualControl
) {
}

record BulkApprovalRequest(
        @NotBlank String operationId,
        @NotBlank String operationType
) {
}
