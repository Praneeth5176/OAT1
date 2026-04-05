package com.example.demo.kms;

import com.example.demo.audit.AuditLogService;
import com.example.demo.workflow.ApprovalWorkflowService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
public class KmsController {

    private final KmsService kmsService;

    public KmsController(KmsService kmsService) {
        this.kmsService = kmsService;
    }

    @GetMapping("/ui/kms/summary")
    public KmsSummaryResponse summary() {
        return kmsService.summary();
    }

    @GetMapping("/ui/kms/policies")
    public List<PolicyResponse> policies() {
        return kmsService.listPolicies();
    }

    @PostMapping("/ui/kms/policies")
    public PolicyResponse createPolicy(@Valid @RequestBody PolicyRequest request) {
        return kmsService.createPolicy(request);
    }

    @GetMapping("/ui/kms/policies/{id}")
    public PolicyResponse policy(@PathVariable String id) {
        return kmsService.policy(id);
    }

    @PostMapping("/ui/kms/policies/{id}/activate")
    public PolicyResponse activatePolicy(@PathVariable String id, @RequestParam(defaultValue = "sec.ops") String approver) {
        return kmsService.activatePolicy(id, approver);
    }

    @GetMapping("/ui/kms/keys")
    public List<KeyDetailResponse> keys() {
        return kmsService.listKeys();
    }

    @GetMapping("/ui/kms/keys/{id}")
    public KeyDetailResponse key(@PathVariable String id) {
        return kmsService.key(id);
    }

    @GetMapping("/ui/kms/keys/{id}/history")
    public List<AuditLogService.AuditRecordView> keyHistory(@PathVariable String id) {
        return kmsService.keyHistory(id);
    }

    @PostMapping("/ui/kms/keys/generate")
    public KeyGenerationResponse generateKey(@Valid @RequestBody KeyGenerationRequest request) {
        return kmsService.generateKey(request);
    }

    @PostMapping("/ui/kms/keys/import")
    public KeyGenerationResponse importKey(@Valid @RequestBody KeyImportRequest request) {
        return kmsService.importKey(request);
    }

    @PutMapping("/ui/kms/keys/{id}/policy")
    public KeyDetailResponse bindPolicy(@PathVariable String id, @Valid @RequestBody KeyPolicyBindingRequest request) {
        return kmsService.bindPolicy(id, request);
    }

    @PostMapping("/ui/kms/keys/{id}/rotate")
    public KeyLifecycleResponse rotate(@PathVariable String id, @Valid @RequestBody KeyLifecycleRequest request) {
        return kmsService.rotateKey(id, request);
    }

    @PostMapping("/ui/kms/keys/{id}/disable")
    public KeyLifecycleResponse disable(@PathVariable String id, @Valid @RequestBody KeyLifecycleRequest request) {
        return kmsService.disableKey(id, request);
    }

    @PostMapping("/ui/kms/keys/{id}/enable")
    public KeyLifecycleResponse enable(@PathVariable String id, @Valid @RequestBody KeyLifecycleRequest request) {
        return kmsService.enableKey(id, request);
    }

    @PostMapping("/ui/kms/keys/{id}/schedule-delete")
    public KeyLifecycleResponse scheduleDelete(@PathVariable String id, @Valid @RequestBody KeyLifecycleRequest request) {
        return kmsService.scheduleDelete(id, request);
    }

    @PostMapping("/ui/kms/keys/{id}/destroy")
    public KeyLifecycleResponse destroy(@PathVariable String id, @Valid @RequestBody KeyLifecycleRequest request) {
        return kmsService.destroyKey(id, request);
    }

    @GetMapping("/ui/kms/operations")
    public List<CryptoOperationView> operations() {
        return kmsService.operations();
    }

    @PostMapping("/ui/kms/crypto")
    public CryptoOperationResponse crypto(@Valid @RequestBody CryptoOperationRequest request) {
        return kmsService.crypto(request);
    }

    @GetMapping("/ui/kms/workflows/pending")
    public List<ApprovalWorkflowService.WorkflowView> pendingWorkflows() {
        return kmsService.pendingWorkflows();
    }

    @GetMapping("/ui/kms/alerts")
    public List<KmsAlertResponse> alerts() {
        return kmsService.alerts();
    }

    @PostMapping("/api/v1/kms/keys/generate")
    public KeyGenerationResponse apiGenerateKey(@Valid @RequestBody KeyGenerationRequest request) {
        return kmsService.generateKey(request);
    }

    @PostMapping("/api/v1/kms/crypto/sign")
    public CryptoOperationResponse sign(@Valid @RequestBody CryptoOperationRequest request) {
        CryptoOperationRequest normalized = request.operation() == null || request.operation().isBlank()
                ? new CryptoOperationRequest(request.keyId(), "SIGN", request.payload(), request.requester(), request.clientApp(), request.context())
                : request;
        return kmsService.crypto(normalized);
    }

    @PostMapping("/api/v1/kms/crypto/verify")
    public CryptoOperationResponse verify(@Valid @RequestBody CryptoOperationRequest request) {
        CryptoOperationRequest normalized = request.operation() == null || request.operation().isBlank()
                ? new CryptoOperationRequest(request.keyId(), "VERIFY", request.payload(), request.requester(), request.clientApp(), request.context())
                : request;
        return kmsService.crypto(normalized);
    }

    @PostMapping("/api/v1/kms/crypto/decrypt")
    public CryptoOperationResponse decrypt(@Valid @RequestBody CryptoOperationRequest request) {
        return kmsService.crypto(request.withOperation("DECRYPT"));
    }

    @PostMapping("/api/v1/kms/certificates/issue")
    public CertificateIssueResponse issue(@Valid @RequestBody CertificateIssueRequest request) {
        return kmsService.issueCertificate(request);
    }
}

record PolicyRequest(
        @NotBlank String tenant,
        @NotBlank String versionNote,
        @NotEmpty List<Map<String, Object>> rules,
        @NotEmpty Map<String, Integer> rateLimits,
        @NotEmpty List<String> allowedRoles,
        @NotBlank String environment,
        @NotBlank String ownerApp
) {
}

record PolicyResponse(
        String policyId,
        String tenant,
        int version,
        String status,
        String versionNote,
        List<String> allowedAlgorithms,
        int rsaMinBits,
        int rsaMaxBits,
        List<String> allowedCurves,
        List<String> approvalRequiredFor,
        Map<String, Integer> rateLimits,
        List<Map<String, Object>> rules,
        List<String> allowedRoles,
        String environment,
        String ownerApp,
        Instant createdAt,
        Instant activatedAt
) {
}

record KeyGenerationRequest(
        @NotBlank String tenant,
        @NotBlank String algorithm,
        @NotBlank String alias,
        @NotBlank String purpose,
        @NotBlank String ownerApp,
        @NotBlank String environment,
        @NotBlank String region,
        Integer keySize,
        String curveName,
        Boolean hsmBacked,
        String policyId,
        Map<String, String> tags
) {
}

record KeyImportRequest(
        @NotBlank String tenant,
        @NotBlank String algorithm,
        @NotBlank String alias,
        @NotBlank String purpose,
        @NotBlank String ownerApp,
        @NotBlank String environment,
        @NotBlank String region,
        @NotBlank String source,
        String policyId
) {
}

record KeyGenerationResponse(
        String keyId,
        String alias,
        String status,
        String protection,
        String limitation,
        int version,
        String workflowId
) {
}

record KeyPolicyBindingRequest(@NotBlank String policyId, @NotBlank String requestedBy) {
}

record KeyLifecycleRequest(@NotBlank String requestedBy, @NotBlank String reason, String comment) {
}

record KeyLifecycleResponse(
        String keyId,
        String operation,
        String status,
        String workflowId,
        String note,
        Instant effectiveAt
) {
}

record CryptoOperationRequest(
        @NotBlank String keyId,
        String operation,
        @NotBlank String payload,
        String requester,
        String clientApp,
        Map<String, Object> context
) {
    CryptoOperationRequest withOperation(String normalizedOperation) {
        return new CryptoOperationRequest(keyId, normalizedOperation, payload, requester, clientApp, context);
    }
}

record CryptoOperationResponse(
        String keyId,
        String operation,
        String status,
        String result,
        String operationId
) {
}

record KmsSummaryResponse(
        long totalKeys,
        long activeKeys,
        long disabledKeys,
        long deletionScheduledKeys,
        long pendingApprovalActions,
        long activePolicies,
        long draftPolicies,
        long cryptoOperations,
        long exportableKeys,
        long staleKeys
) {
}

record KeyDetailResponse(
        String keyId,
        String alias,
        String tenant,
        String ownerApp,
        String environment,
        String region,
        String algorithm,
        Integer keySize,
        String curveName,
        String purpose,
        int version,
        String status,
        boolean exportable,
        String protection,
        boolean hsmBacked,
        String hsmKeyReference,
        String policyId,
        String policyStatus,
        String workflowId,
        Instant createdAt,
        Instant updatedAt,
        Instant lastUsedAt,
        Instant rotationDueAt,
        Instant deletionScheduledAt,
        String lastOperation,
        Map<String, String> tags
) {
}

record CryptoOperationView(
        String operationId,
        String keyId,
        String alias,
        String operation,
        String status,
        String requester,
        String clientApp,
        String policyDecision,
        String resultSummary,
        Instant createdAt
) {
}

record KmsAlertResponse(
        String severity,
        String title,
        String detail,
        String resourceId,
        String recommendedAction
) {
}
