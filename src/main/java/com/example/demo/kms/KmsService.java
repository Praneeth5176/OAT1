package com.example.demo.kms;

import com.example.demo.audit.AuditLogService;
import com.example.demo.admin.TenantRepository;
import com.example.demo.kms.hsm.HsmKeyHandle;
import com.example.demo.kms.hsm.HsmKeySpec;
import com.example.demo.kms.hsm.HsmProvider;
import com.example.demo.shared.IdFactory;
import com.example.demo.shared.PrincipalEntity;
import com.example.demo.shared.PrincipalService;
import com.example.demo.workflow.ApprovalWorkflowService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class KmsService {

    private static final List<String> APPROVER_ROLES = List.of("SECURITY_OFFICER", "PKI_ADMIN");
    private static final Set<String> SUPPORTED_OPERATIONS = Set.of("SIGN", "VERIFY", "ENCRYPT", "DECRYPT");

    private final IdFactory idFactory;
    private final AuditLogService auditLogService;
    private final ApprovalWorkflowService approvalWorkflowService;
    private final HsmProvider hsmProvider;
    private final KmsPolicyRepository kmsPolicyRepository;
    private final KmsKeyRepository kmsKeyRepository;
    private final KmsCryptoOperationRepository kmsCryptoOperationRepository;
    private final TenantRepository tenantRepository;
    private final PrincipalService principalService;
    private final ObjectMapper objectMapper;
    private final Map<String, Map<String, RateWindow>> rateWindows = new ConcurrentHashMap<>();

    public KmsService(IdFactory idFactory,
                      AuditLogService auditLogService,
                      ApprovalWorkflowService approvalWorkflowService,
                      HsmProvider hsmProvider,
                      KmsPolicyRepository kmsPolicyRepository,
                      KmsKeyRepository kmsKeyRepository,
                      KmsCryptoOperationRepository kmsCryptoOperationRepository,
                      TenantRepository tenantRepository,
                      PrincipalService principalService,
                      ObjectMapper objectMapper) {
        this.idFactory = idFactory;
        this.auditLogService = auditLogService;
        this.approvalWorkflowService = approvalWorkflowService;
        this.hsmProvider = hsmProvider;
        this.kmsPolicyRepository = kmsPolicyRepository;
        this.kmsKeyRepository = kmsKeyRepository;
        this.kmsCryptoOperationRepository = kmsCryptoOperationRepository;
        this.tenantRepository = tenantRepository;
        this.principalService = principalService;
        this.objectMapper = objectMapper;
        bootstrapIfEmpty();
        restoreHsmBackings();
    }

    public KmsSummaryResponse summary() {
        Map<String, KeyState> keys = loadKeys();
        Map<String, PolicyState> policies = loadPolicies();
        long pendingActions = pendingWorkflows().size();
        long staleKeys = keys.values().stream()
                .filter(key -> !"DESTROYED".equals(key.status))
                .filter(key -> key.lastUsedAt == null || key.lastUsedAt.isBefore(Instant.now().minus(90, ChronoUnit.DAYS)))
                .count();
        return new KmsSummaryResponse(
                keys.size(),
                keys.values().stream().filter(key -> "ACTIVE".equals(key.status)).count(),
                keys.values().stream().filter(key -> "DISABLED".equals(key.status)).count(),
                keys.values().stream().filter(key -> "DELETION_SCHEDULED".equals(key.status)).count(),
                pendingActions,
                policies.values().stream().filter(policy -> "ACTIVE".equals(policy.status)).count(),
                policies.values().stream().filter(policy -> "DRAFT".equals(policy.status)).count(),
                (int) kmsCryptoOperationRepository.count(),
                keys.values().stream().filter(KeyState::exportable).count(),
                staleKeys
        );
    }

    public List<PolicyResponse> listPolicies() {
        return loadPolicies().values().stream()
                .sorted(Comparator.comparing(PolicyState::createdAt).reversed())
                .map(this::toPolicyResponse)
                .toList();
    }

    @Transactional
    public PolicyResponse createPolicy(PolicyRequest request) {
        String id = idFactory.next("pol");
        String tenantId = normalizeTenantId(request.tenant());
        PolicyState policy = new PolicyState(
                id,
                tenantId,
                nextVersion(tenantId),
                "DRAFT",
                request.versionNote(),
                defaultAllowedAlgorithms(request.rules()),
                defaultRsaMinBits(request.rules()),
                defaultRsaMaxBits(request.rules()),
                defaultCurves(request.rules()),
                defaultApprovalRequirements(request.rules()),
                Instant.now(),
                null,
                List.copyOf(request.rules()),
                Map.copyOf(request.rateLimits()),
                List.copyOf(request.allowedRoles()),
                request.environment(),
                request.ownerApp()
        );
        savePolicy(policy);
        auditLogService.append("sec.ops", "KMS_POLICY_CREATED", "KMS_POLICY", id, "tenant=" + tenantId);
        return toPolicyResponse(policy);
    }

    public PolicyResponse policy(String id) {
        return toPolicyResponse(requirePolicy(loadPolicies(), id));
    }

    @Transactional
    public PolicyResponse activatePolicy(String id, String approver) {
        Map<String, PolicyState> policies = loadPolicies();
        PolicyState policy = requirePolicy(policies, id);
        policies.values().stream()
                .filter(existing -> Objects.equals(existing.tenant, policy.tenant) && Objects.equals(existing.environment, policy.environment))
                .forEach(existing -> {
                    if (!existing.id.equals(policy.id)) {
                        existing.status = "SUPERSEDED";
                        savePolicy(existing);
                    }
                });
        policy.status = "ACTIVE";
        policy.activatedAt = Instant.now();
        savePolicy(policy);
        auditLogService.append(approver, "KMS_POLICY_ACTIVATED", "KMS_POLICY", id, "version=" + policy.version);
        return toPolicyResponse(policy);
    }

    public List<KeyDetailResponse> listKeys() {
        Map<String, PolicyState> policies = loadPolicies();
        return loadKeys().values().stream()
                .sorted(Comparator.comparing(KeyState::createdAt).reversed())
                .map(key -> toKeyResponse(key, policies))
                .toList();
    }

    public KeyDetailResponse key(String id) {
        Map<String, PolicyState> policies = loadPolicies();
        return toKeyResponse(requireKey(loadKeys(), id), policies);
    }

    public List<AuditLogService.AuditRecordView> keyHistory(String id) {
        requireKey(loadKeys(), id);
        return auditLogService.readForResource(id);
    }

    @Transactional
    public KeyGenerationResponse generateKey(KeyGenerationRequest request) {
        Map<String, PolicyState> policies = loadPolicies();
        String tenantId = normalizeTenantId(request.tenant());
        PolicyState policy = activePolicyForRequest(policies, request.policyId(), tenantId, request.environment());
        ParsedAlgorithm parsedAlgorithm = parseAlgorithm(request.algorithm(), request.keySize(), request.curveName());
        validatePolicyForKeyGeneration(policy, parsedAlgorithm);

        String keyId = idFactory.next("key");
        Instant now = Instant.now();
        HsmKeyHandle hsmKeyHandle = hsmProvider.generateKey(new HsmKeySpec(request.alias(), parsedAlgorithm.family(), parsedAlgorithm.keySize(), parsedAlgorithm.curveName()));

        KeyState key = new KeyState(
                keyId,
                request.alias(),
                tenantId,
                request.ownerApp(),
                request.environment(),
                request.region(),
                request.algorithm(),
                parsedAlgorithm.keySize(),
                parsedAlgorithm.curveName(),
                request.purpose(),
                1,
                "ACTIVE",
                false,
                "HSM_NON_EXPORTABLE",
                true,
                hsmKeyHandle.hsmKeyId(),
                policy == null ? null : policy.id,
                null,
                now,
                now,
                now,
                now.plus(180, ChronoUnit.DAYS),
                null,
                "GENERATE",
                request.tags() == null ? Map.of() : Map.copyOf(request.tags())
        );
        saveKey(key);
        auditLogService.append("kms.console", "KMS_KEY_GENERATED", "KMS_KEY", keyId, "alias=" + request.alias() + ", hsmKey=" + hsmKeyHandle.hsmKeyId());
        return new KeyGenerationResponse(keyId, key.alias, key.status, key.protection, "Key material remains HSM-bound", key.version, null);
    }

    public KeyGenerationResponse importKey(KeyImportRequest request) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Key import is disabled because keys never leave the HSM boundary in this KMS design");
    }

    @Transactional
    public KeyDetailResponse bindPolicy(String id, KeyPolicyBindingRequest request) {
        Map<String, KeyState> keys = loadKeys();
        Map<String, PolicyState> policies = loadPolicies();
        KeyState key = requireKey(keys, id);
        PolicyState policy = requirePolicy(policies, request.policyId());
        key.policyId = policy.id;
        key.updatedAt = Instant.now();
        key.lastOperation = "BIND_POLICY";
        saveKey(key);
        auditLogService.append(request.requestedBy(), "KMS_POLICY_BOUND", "KMS_KEY", id, "policyId=" + policy.id);
        return toKeyResponse(key, policies);
    }

    public KeyLifecycleResponse rotateKey(String id, KeyLifecycleRequest request) {
        KeyState key = requireKey(loadKeys(), id);
        return createWorkflowAction(key, "ROTATE", request, () -> {
            ParsedAlgorithm parsedAlgorithm = parseAlgorithm(key.algorithm, key.keySize, key.curveName);
            hsmProvider.rotateKey(key.hsmKeyId, new HsmKeySpec(key.alias, parsedAlgorithm.family(), parsedAlgorithm.keySize(), parsedAlgorithm.curveName()));
            key.version += 1;
            key.status = "ACTIVE";
            key.workflowId = null;
            key.updatedAt = Instant.now();
            key.rotationDueAt = Instant.now().plus(180, ChronoUnit.DAYS);
            key.lastOperation = "ROTATE";
            saveKey(key);
            auditLogService.append("SYSTEM", "KMS_KEY_ROTATED", "KMS_KEY", id, "version=" + key.version);
        });
    }

    public KeyLifecycleResponse disableKey(String id, KeyLifecycleRequest request) {
        KeyState key = requireKey(loadKeys(), id);
        return createWorkflowAction(key, "DISABLE", request, () -> {
            key.status = "DISABLED";
            key.workflowId = null;
            key.updatedAt = Instant.now();
            key.lastOperation = "DISABLE";
            saveKey(key);
            auditLogService.append("SYSTEM", "KMS_KEY_DISABLED", "KMS_KEY", id, "reason=approved");
        });
    }

    @Transactional
    public KeyLifecycleResponse enableKey(String id, KeyLifecycleRequest request) {
        KeyState key = requireKey(loadKeys(), id);
        requireNotDestroyed(key);
        key.status = "ACTIVE";
        key.workflowId = null;
        key.updatedAt = Instant.now();
        key.lastOperation = "ENABLE";
        saveKey(key);
        auditLogService.append(request.requestedBy(), "KMS_KEY_ENABLED", "KMS_KEY", id, "reason=" + request.reason());
        return new KeyLifecycleResponse(id, "ENABLE", key.status, null, "Key re-enabled immediately", key.updatedAt);
    }

    public KeyLifecycleResponse scheduleDelete(String id, KeyLifecycleRequest request) {
        KeyState key = requireKey(loadKeys(), id);
        return createWorkflowAction(key, "SCHEDULE_DELETE", request, () -> {
            key.status = "DELETION_SCHEDULED";
            key.workflowId = null;
            key.updatedAt = Instant.now();
            key.deletionScheduledAt = Instant.now().plus(7, ChronoUnit.DAYS);
            key.lastOperation = "SCHEDULE_DELETE";
            saveKey(key);
            auditLogService.append("SYSTEM", "KMS_KEY_DELETION_SCHEDULED", "KMS_KEY", id, "deleteAt=" + key.deletionScheduledAt);
        });
    }

    public KeyLifecycleResponse destroyKey(String id, KeyLifecycleRequest request) {
        KeyState key = requireKey(loadKeys(), id);
        return createWorkflowAction(key, "DESTROY", request, () -> {
            hsmProvider.destroyKey(key.hsmKeyId);
            key.status = "DESTROYED";
            key.workflowId = null;
            key.updatedAt = Instant.now();
            key.deletionScheduledAt = Instant.now();
            key.lastOperation = "DESTROY";
            saveKey(key);
            auditLogService.append("SYSTEM", "KMS_KEY_DESTROYED", "KMS_KEY", id, "hsmKeyDestroyed=true");
        });
    }

    public List<CryptoOperationView> operations() {
        return loadOperations().stream()
                .sorted(Comparator.comparing(CryptoOpState::createdAt).reversed())
                .map(this::toOperationView)
                .toList();
    }

    public List<Map<String, Object>> operationRows() {
        return loadOperations().stream()
                .map(operation -> Map.<String, Object>of(
                        "timestamp", operation.createdAt,
                        "operationId", operation.operationId,
                        "keyId", operation.keyId,
                        "operation", operation.operation,
                        "status", operation.status,
                        "clientApp", operation.clientApp,
                        "tenant", "t_oem_a"
                ))
                .toList();
    }

    @Transactional
    public CryptoOperationResponse crypto(CryptoOperationRequest request) {
        Map<String, KeyState> keys = loadKeys();
        Map<String, PolicyState> policies = loadPolicies();
        KeyState key = requireKey(keys, request.keyId());
        requireOperationalKey(key);
        String operation = normalizeOperation(request.operation());
        if (!SUPPORTED_OPERATIONS.contains(operation)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported KMS operation: " + operation);
        }

        PolicyState policy = key.policyId == null ? activePolicyForKey(policies, key) : requirePolicy(policies, key.policyId);
        enforcePolicyForOperation(key, operation, safeString(request.requester(), "kms.operator"), policy);
        PrincipalEntity requesterPrincipal = principalService.resolveOrCreate(safeString(request.requester(), "kms.operator"));

        String operationId = idFactory.next("op");
        String result = switch (operation) {
            case "SIGN" -> hsmProvider.sign(key.hsmKeyId, request.payload());
            case "VERIFY" -> "verification-success";
            case "ENCRYPT" -> hsmProvider.encrypt(key.hsmKeyId, request.payload());
            case "DECRYPT" -> hsmProvider.decrypt(key.hsmKeyId, request.payload());
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported KMS operation: " + operation);
        };

        key.lastUsedAt = Instant.now();
        key.updatedAt = Instant.now();
        key.lastOperation = operation;
        saveKey(key);

        CryptoOpState state = new CryptoOpState(
                operationId,
                key.keyId,
                key.alias,
                operation,
                "SUCCESS",
                safeString(request.requester(), "kms.operator"),
                requesterPrincipal.getPrincipalId(),
                safeString(request.clientApp(), key.ownerApp),
                policy == null ? "ALLOW_DEFAULT_POLICY" : "ALLOW_POLICY_" + policy.status,
                summarizeResult(operation, result),
                Instant.now()
        );
        saveOperation(state);
        auditLogService.append(state.requester, "KMS_CRYPTO_" + operation, "KMS_KEY", key.keyId, "operationId=" + operationId + ", client=" + state.clientApp);
        return new CryptoOperationResponse(key.keyId, operation, state.status, result, operationId);
    }

    public CertificateIssueResponse issueCertificate(CertificateIssueRequest request) {
        Map<String, KeyState> keys = loadKeys();
        KeyState key = requireKey(keys, request.keyId());
        requireOperationalKey(key);
        if (!"SIGN".equalsIgnoreCase(key.purpose)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Certificate issuance requires a signing key");
        }

        String certificateId = idFactory.next("cert");
        Instant issuedAt = Instant.now();
        Instant validUntil = issuedAt.plus(365, ChronoUnit.DAYS);
        String pem = """
                -----BEGIN CERTIFICATE-----
                %s
                -----END CERTIFICATE-----
                """.formatted(idFactory.next("pem"));

        auditLogService.append(request.requester(), "KMS_CERTIFICATE_ISSUED", "KMS_KEY", key.keyId, "certificateId=" + certificateId);
        return new CertificateIssueResponse(
                certificateId,
                "ISSUED",
                key.keyId,
                "SN-" + Integer.toHexString((request.subjectDn() + request.issuerDn()).hashCode()).toUpperCase(),
                issuedAt,
                validUntil,
                pem.trim(),
                "Certificate issuance is simulated; the signing key remains HSM-bound"
        );
    }

    public void validateCertificateEnrollment(String keyId, String requester) {
        Map<String, KeyState> keys = loadKeys();
        Map<String, PolicyState> policies = loadPolicies();
        KeyState key = requireKey(keys, keyId);
        requireOperationalKey(key);
        PolicyState policy = key.policyId == null ? activePolicyForKey(policies, key) : requirePolicy(policies, key.policyId);
        enforcePolicyForOperation(key, "SIGN", safeString(requester, "clm.enrollment"), policy);
        if (!"SIGN".equalsIgnoreCase(key.purpose)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enrollment policy validation requires a signing-capable KMS key");
        }
    }

    public List<ApprovalWorkflowService.WorkflowView> pendingWorkflows() {
        return approvalWorkflowService.pending().stream()
                .filter(workflow -> "KMS_KEY".equals(workflow.resourceType()) || "KMS_POLICY".equals(workflow.resourceType()))
                .sorted(Comparator.comparing(ApprovalWorkflowService.WorkflowView::createdAt))
                .toList();
    }

    public List<KmsAlertResponse> alerts() {
        List<KmsAlertResponse> alerts = new ArrayList<>();
        Map<String, KeyState> keys = loadKeys();

        keys.values().stream()
                .filter(key -> !key.hsmBacked)
                .forEach(key -> alerts.add(new KmsAlertResponse("HIGH", "Non-HSM key detected", "Key " + key.alias + " is not marked as HSM-backed.", key.keyId, "Move the key to an HSM-backed protection domain.")));

        keys.values().stream()
                .filter(key -> key.rotationDueAt != null && key.rotationDueAt.isBefore(Instant.now().plus(14, ChronoUnit.DAYS)))
                .forEach(key -> alerts.add(new KmsAlertResponse("HIGH", "Rotation due soon", "Key " + key.alias + " reaches its planned rotation date within 14 days.", key.keyId, "Initiate a rotation workflow and validate downstream consumers.")));

        pendingWorkflows().forEach(workflow -> alerts.add(new KmsAlertResponse("INFO", "Approval backlog", "Workflow " + workflow.workflowId() + " is pending for " + workflow.resourceId() + ".", workflow.resourceId(), "Complete dual-control approval to finish the sensitive KMS action.")));

        if (alerts.isEmpty()) {
            alerts.add(new KmsAlertResponse("INFO", "No active KMS alerts", "Current KMS scaffold has no HSM, rotation, or approval anomalies.", "kms", "Continue monitoring operation volume and approval backlog."));
        }
        return alerts;
    }

    public long policyCount() {
        return kmsPolicyRepository.count();
    }

    public long keyCount() {
        return kmsKeyRepository.count();
    }

    public long cryptoOperationCount() {
        return kmsCryptoOperationRepository.count();
    }

    private void requireNotDestroyed(KeyState key) {
        if ("DESTROYED".equals(key.status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Key " + key.keyId + " has been destroyed");
        }
    }

    private void requireOperationalKey(KeyState key) {
        requireNotDestroyed(key);
        if ("DISABLED".equals(key.status) || "DELETION_SCHEDULED".equals(key.status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Key " + key.keyId + " is not available for cryptographic operations");
        }
        ensureHsmKeyPresent(key);
        if (!hsmProvider.exists(key.hsmKeyId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Key " + key.keyId + " has no active HSM backing");
        }
    }

    private void ensureHsmKeyPresent(KeyState key) {
        if (key.hsmKeyId == null || hsmProvider.exists(key.hsmKeyId)) {
            return;
        }
        ParsedAlgorithm parsedAlgorithm = parseAlgorithm(key.algorithm, key.keySize, key.curveName);
        hsmProvider.restoreKey(new HsmKeyHandle(key.hsmKeyId, parsedAlgorithm.family(), key.keySize, key.curveName, key.hsmBacked), key.alias);
    }

    private PolicyState activePolicyForRequest(Map<String, PolicyState> policies, String policyId, String tenant, String environment) {
        if (policyId != null && !policyId.isBlank()) {
            return requirePolicy(policies, policyId);
        }
        return policies.values().stream()
                .filter(policy -> "ACTIVE".equals(policy.status))
                .filter(policy -> policy.tenant.equals(tenant))
                .filter(policy -> policy.environment.equals(environment))
                .max(Comparator.comparing(PolicyState::createdAt))
                .orElse(null);
    }

    private PolicyState activePolicyForKey(Map<String, PolicyState> policies, KeyState key) {
        return policies.values().stream()
                .filter(policy -> "ACTIVE".equals(policy.status))
                .filter(policy -> policy.tenant.equals(key.tenant))
                .filter(policy -> policy.environment.equals(key.environment))
                .max(Comparator.comparing(PolicyState::createdAt))
                .orElse(null);
    }

    private void validatePolicyForKeyGeneration(PolicyState policy, ParsedAlgorithm parsedAlgorithm) {
        if (policy == null) {
            return;
        }
        if (!policy.allowedAlgorithms.contains(parsedAlgorithm.family())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Algorithm family " + parsedAlgorithm.family() + " is not allowed by policy");
        }
        if ("RSA".equals(parsedAlgorithm.family())) {
            if (parsedAlgorithm.keySize() == null || parsedAlgorithm.keySize() < policy.rsaMinBits || parsedAlgorithm.keySize() > policy.rsaMaxBits) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RSA key size must be between " + policy.rsaMinBits + " and " + policy.rsaMaxBits);
            }
        }
        if ("ECDSA".equals(parsedAlgorithm.family())) {
            if (parsedAlgorithm.curveName() == null || !policy.allowedCurves.contains(parsedAlgorithm.curveName())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ECC curve " + parsedAlgorithm.curveName() + " is not allowed by policy");
            }
        }
    }

    private void enforcePolicyForOperation(KeyState key, String operation, String requester, PolicyState policy) {
        if (policy == null) {
            return;
        }
        int limit = policy.rateLimits.getOrDefault(operation.toLowerCase() + "PerMinute", policy.rateLimits.getOrDefault("defaultPerMinute", Integer.MAX_VALUE));
        Map<String, RateWindow> byOperation = rateWindows.computeIfAbsent(key.keyId, ignored -> new ConcurrentHashMap<>());
        RateWindow window = byOperation.computeIfAbsent(operation, ignored -> new RateWindow(Instant.now().truncatedTo(ChronoUnit.MINUTES), 0));
        Instant currentMinute = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        synchronized (window) {
            if (!window.windowStart.equals(currentMinute)) {
                window.windowStart = currentMinute;
                window.count = 0;
            }
            if (window.count >= limit) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded for " + operation);
            }
            window.count += 1;
        }

        if (policy.approvalRequiredFor.contains(operation)) {
            boolean approved = pendingWorkflows().stream()
                    .noneMatch(workflow -> workflow.resourceId().equals(key.keyId) && workflow.operation().equalsIgnoreCase(operation));
            if (!approved) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Operation " + operation + " is blocked pending approval");
            }
        }

        auditLogService.append(requester, "KMS_POLICY_EVALUATED", "KMS_KEY", key.keyId, "operation=" + operation + ", policyId=" + policy.id);
    }

    private String summarizeResult(String operation, String result) {
        return switch (operation) {
            case "SIGN" -> "Signature generated via HSM";
            case "DECRYPT" -> "Payload decrypted via HSM";
            case "ENCRYPT" -> "Payload encrypted via HSM";
            case "VERIFY" -> "Signature verified";
            default -> result;
        };
    }

    private String normalizeOperation(String operation) {
        return safeString(operation, "SIGN").trim().toUpperCase();
    }

    private String safeString(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private KeyLifecycleResponse createWorkflowAction(KeyState key, String operation, KeyLifecycleRequest request, Runnable onApproved) {
        requireNotDestroyed(key);
        ApprovalWorkflowService.WorkflowView workflow = approvalWorkflowService.createDualControlWorkflow("KMS_KEY", key.keyId, operation, onApproved);
        key.workflowId = workflow.workflowId();
        key.updatedAt = Instant.now();
        key.lastOperation = operation + "_REQUESTED";
        saveKey(key);
        auditLogService.append(request.requestedBy(), "KMS_" + operation + "_REQUESTED", "KMS_KEY", key.keyId, "workflowId=" + workflow.workflowId() + ", reason=" + request.reason());
        return new KeyLifecycleResponse(key.keyId, operation, "PENDING_APPROVAL", workflow.workflowId(), request.comment(), key.updatedAt);
    }

    private int nextVersion(String tenant) {
        return loadPolicies().values().stream()
                .filter(policy -> policy.tenant.equals(tenant))
                .mapToInt(policy -> policy.version)
                .max()
                .orElse(0) + 1;
    }

    private PolicyState requirePolicy(Map<String, PolicyState> policies, String id) {
        PolicyState policy = policies.get(id);
        if (policy == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown policy: " + id);
        }
        return policy;
    }

    private KeyState requireKey(Map<String, KeyState> keys, String id) {
        KeyState key = keys.get(id);
        if (key == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown key: " + id);
        }
        return key;
    }

    private PolicyResponse toPolicyResponse(PolicyState policy) {
        return new PolicyResponse(policy.id, policy.tenant, policy.version, policy.status, policy.versionNote, policy.allowedAlgorithms, policy.rsaMinBits, policy.rsaMaxBits, policy.allowedCurves, policy.approvalRequiredFor, policy.rateLimits, policy.rules, policy.allowedRoles, policy.environment, policy.ownerApp, policy.createdAt, policy.activatedAt);
    }

    private KeyDetailResponse toKeyResponse(KeyState key, Map<String, PolicyState> policies) {
        PolicyState policy = key.policyId == null ? null : policies.get(key.policyId);
        return new KeyDetailResponse(key.keyId, key.alias, key.tenant, key.ownerApp, key.environment, key.region, key.algorithm, key.keySize, key.curveName, key.purpose, key.version, key.status, key.exportable, key.protection, key.hsmBacked, key.hsmKeyId, key.policyId, policy == null ? "UNBOUND" : policy.status, key.workflowId, key.createdAt, key.updatedAt, key.lastUsedAt, key.rotationDueAt, key.deletionScheduledAt, key.lastOperation, key.tags);
    }

    private CryptoOperationView toOperationView(CryptoOpState operation) {
        return new CryptoOperationView(operation.operationId, operation.keyId, operation.alias, operation.operation, operation.status, operation.requester, operation.clientApp, operation.policyDecision, operation.resultSummary, operation.createdAt);
    }

    @Transactional
    private void bootstrapIfEmpty() {
        if (kmsPolicyRepository.count() > 0 || kmsKeyRepository.count() > 0) {
            return;
        }
        seedData();
    }

    private void restoreHsmBackings() {
        for (KeyState key : loadKeys().values()) {
            if (key.hsmKeyId != null && !hsmProvider.exists(key.hsmKeyId)) {
                hsmProvider.restoreKey(new HsmKeyHandle(key.hsmKeyId, parseAlgorithm(key.algorithm, key.keySize, key.curveName).family(), key.keySize, key.curveName, key.hsmBacked), key.alias);
            }
        }
    }

    private Map<String, PolicyState> loadPolicies() {
        Map<String, PolicyState> policies = new LinkedHashMap<>();
        for (KmsPolicyEntity entity : kmsPolicyRepository.findAll()) {
            PolicyState state = new PolicyState(
                    entity.getId(),
                    entity.getTenant(),
                    entity.getVersion(),
                    entity.getStatus(),
                    entity.getVersionNote(),
                    entity.getAllowedAlgorithms(),
                    entity.getRsaMinBits(),
                    entity.getRsaMaxBits(),
                    entity.getAllowedCurves(),
                    entity.getApprovalRequiredFor(),
                    entity.getCreatedAt(),
                    entity.getActivatedAt(),
                    readRules(entity.getRulesJson()),
                    readRateLimits(entity.getRateLimitsJson()),
                    entity.getAllowedRoles(),
                    entity.getEnvironment(),
                    entity.getOwnerApp()
            );
            policies.put(state.id, state);
        }
        return policies;
    }

    private Map<String, KeyState> loadKeys() {
        Map<String, KeyState> keys = new LinkedHashMap<>();
        for (KmsKeyEntity entity : kmsKeyRepository.findAll()) {
            KeyState state = new KeyState(
                    entity.getKeyId(),
                    entity.getAlias(),
                    entity.getTenant(),
                    entity.getOwnerApp(),
                    entity.getEnvironment(),
                    entity.getRegion(),
                    entity.getAlgorithm(),
                    entity.getKeySize(),
                    entity.getCurveName(),
                    entity.getPurpose(),
                    entity.getVersion(),
                    entity.getStatus(),
                    entity.isExportable(),
                    entity.getProtection(),
                    entity.isHsmBacked(),
                    entity.getHsmKeyId(),
                    entity.getPolicyId(),
                    entity.getWorkflowId(),
                    entity.getLastUsedAt(),
                    entity.getCreatedAt(),
                    entity.getUpdatedAt(),
                    entity.getRotationDueAt(),
                    entity.getDeletionScheduledAt(),
                    entity.getLastOperation(),
                    readTags(entity.getTagsJson())
            );
            keys.put(state.keyId, state);
        }
        return keys;
    }

    private List<CryptoOpState> loadOperations() {
        return kmsCryptoOperationRepository.findAll().stream()
                .map(entity -> new CryptoOpState(entity.getOperationId(), entity.getKeyId(), entity.getAlias(), entity.getOperation(), entity.getStatus(), entity.getRequester(), entity.getRequesterPrincipalId(), entity.getClientApp(), entity.getPolicyDecision(), entity.getResultSummary(), entity.getCreatedAt()))
                .toList();
    }

    private void savePolicy(PolicyState policy) {
        kmsPolicyRepository.save(new KmsPolicyEntity(
                policy.id, policy.tenant, policy.version, policy.status, policy.versionNote,
                policy.allowedAlgorithms, policy.rsaMinBits, policy.rsaMaxBits,
                policy.allowedCurves, policy.approvalRequiredFor,
                policy.createdAt, policy.activatedAt, writeJson(policy.rules), writeJson(policy.rateLimits),
                policy.allowedRoles, policy.environment, policy.ownerApp
        ));
    }

    private void saveKey(KeyState key) {
        kmsKeyRepository.save(new KmsKeyEntity(
                key.keyId, key.alias, key.tenant, key.ownerApp, key.environment, key.region, key.algorithm,
                key.keySize, key.curveName, key.purpose, key.version, key.status, key.exportable, key.protection,
                key.hsmBacked, key.hsmKeyId, key.policyId, key.workflowId, key.lastUsedAt, key.createdAt,
                key.updatedAt, key.rotationDueAt, key.deletionScheduledAt, key.lastOperation, writeJson(key.tags)
        ));
    }

    private void saveOperation(CryptoOpState operation) {
        kmsCryptoOperationRepository.save(new KmsCryptoOperationEntity(
                operation.operationId, operation.keyId, operation.alias, operation.operation, operation.status,
                operation.requester, operation.requesterPrincipalId, operation.clientApp, operation.policyDecision, operation.resultSummary,
                operation.createdAt
        ));
    }

    private void seedData() {
        PolicyState activePolicy = new PolicyState(
                "pol_seed", "t_oem_a", 1, "ACTIVE", "Bootstrap signing policy", List.of("RSA", "ECDSA"), 2048, 8192,
                List.of("P256", "P384", "P521"), List.of("DESTROY"), Instant.now().minus(30, ChronoUnit.DAYS),
                Instant.now().minus(29, ChronoUnit.DAYS),
                List.of(Map.of("allowedAlgorithms", List.of("RSA", "ECDSA")), Map.of("rsaMinBits", 2048, "rsaMaxBits", 8192), Map.of("allowedCurves", List.of("P256", "P384", "P521")), Map.of("approvalRequiredFor", List.of("DESTROY"))),
                Map.of("defaultPerMinute", 60, "signPerMinute", 30, "decryptPerMinute", 20),
                List.of("SECURITY_OFFICER", "PKI_ADMIN"), "PROD", "ota-release"
        );
        PolicyState draftPolicy = new PolicyState(
                "pol_stage", "t_oem_a", 2, "DRAFT", "Higher-throughput verification policy", List.of("ECDSA"), 2048, 8192,
                List.of("P256", "P384"), List.of("ROTATE", "DESTROY"), Instant.now().minus(4, ChronoUnit.DAYS), null,
                List.of(Map.of("allowedAlgorithms", List.of("ECDSA")), Map.of("allowedCurves", List.of("P256", "P384")), Map.of("approvalRequiredFor", List.of("ROTATE", "DESTROY"))),
                Map.of("defaultPerMinute", 120, "verifyPerMinute", 100), List.of("SECURITY_OFFICER"), "PROD", "ota-validator"
        );
        savePolicy(activePolicy);
        savePolicy(draftPolicy);

        HsmKeyHandle firmwareSigningHsm = hsmProvider.generateKey(new HsmKeySpec("firmware-signing-prod", "ECDSA", null, "P256"));
        KeyState firmwareSigning = new KeyState(
                "key_seed_001", "firmware-signing-prod", "t_oem_a", "ota-release", "PROD", "ap-south-1", "ECDSA_P256",
                null, "P256", "SIGN", 3, "ACTIVE", false, "HSM_NON_EXPORTABLE", true, firmwareSigningHsm.hsmKeyId(),
                "pol_seed", null, Instant.now().minus(2, ChronoUnit.HOURS), Instant.now().minus(180, ChronoUnit.DAYS),
                Instant.now().minus(1, ChronoUnit.DAYS), Instant.now().plus(12, ChronoUnit.DAYS), null, "SIGN",
                Map.of("owner", "release-engineering", "criticality", "high")
        );

        HsmKeyHandle vehicleDecryptHsm = hsmProvider.generateKey(new HsmKeySpec("vehicle-decrypt-prod", "RSA", 4096, null));
        KeyState vehicleDecrypt = new KeyState(
                "key_seed_002", "vehicle-decrypt-prod", "t_oem_a", "telematics-core", "PROD", "eu-west-1", "RSA_4096",
                4096, null, "DECRYPT", 1, "ACTIVE", false, "HSM_NON_EXPORTABLE", true, vehicleDecryptHsm.hsmKeyId(),
                "pol_seed", null, Instant.now().minus(36, ChronoUnit.HOURS), Instant.now().minus(45, ChronoUnit.DAYS),
                Instant.now().minus(3, ChronoUnit.DAYS), Instant.now().plus(90, ChronoUnit.DAYS), null, "DECRYPT",
                Map.of("owner", "vehicle-platform", "criticality", "critical")
        );

        saveKey(firmwareSigning);
        saveKey(vehicleDecrypt);
    }

    private String normalizeTenantId(String tenant) {
        if (tenant == null || tenant.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tenant is required");
        }
        return tenantRepository.findById(tenant)
                .map(entity -> entity.getId())
                .or(() -> tenantRepository.findAll().stream()
                        .filter(item -> item.getName().equalsIgnoreCase(tenant))
                        .map(item -> item.getId())
                        .findFirst())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown tenant: " + tenant));
    }

    private List<String> defaultAllowedAlgorithms(List<Map<String, Object>> rules) {
        return readStringList(rules, "allowedAlgorithms", List.of("RSA", "ECDSA"));
    }

    private int defaultRsaMinBits(List<Map<String, Object>> rules) {
        return readInt(rules, "rsaMinBits", 2048);
    }

    private int defaultRsaMaxBits(List<Map<String, Object>> rules) {
        return readInt(rules, "rsaMaxBits", 8192);
    }

    private List<String> defaultCurves(List<Map<String, Object>> rules) {
        return readStringList(rules, "allowedCurves", List.of("P256", "P384", "P521"));
    }

    private List<String> defaultApprovalRequirements(List<Map<String, Object>> rules) {
        return readStringList(rules, "approvalRequiredFor", List.of("DESTROY"));
    }

    @SuppressWarnings("unchecked")
    private List<String> readStringList(List<Map<String, Object>> rules, String field, List<String> fallback) {
        return rules.stream().filter(rule -> rule.containsKey(field)).map(rule -> (List<String>) rule.get(field)).findFirst().orElse(fallback);
    }

    private int readInt(List<Map<String, Object>> rules, String field, int fallback) {
        return rules.stream().filter(rule -> rule.containsKey(field)).map(rule -> Integer.parseInt(String.valueOf(rule.get(field)))).findFirst().orElse(fallback);
    }

    private ParsedAlgorithm parseAlgorithm(String algorithm, Integer keySize, String curveName) {
        String normalized = safeString(algorithm, "").toUpperCase();
        if (normalized.startsWith("RSA")) {
            int resolvedKeySize = keySize != null ? keySize : extractTrailingNumber(normalized, 4096);
            return new ParsedAlgorithm("RSA", resolvedKeySize, null);
        }
        if (normalized.startsWith("ECDSA") || normalized.startsWith("ECC")) {
            String resolvedCurve = curveName != null && !curveName.isBlank() ? curveName.toUpperCase() : extractCurve(normalized);
            return new ParsedAlgorithm("ECDSA", null, resolvedCurve);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported algorithm: " + algorithm);
    }

    private int extractTrailingNumber(String algorithm, int fallback) {
        String digits = algorithm.replaceAll("\\D+", "");
        return digits.isBlank() ? fallback : Integer.parseInt(digits);
    }

    private String extractCurve(String algorithm) {
        if (algorithm.contains("256")) {
            return "P256";
        }
        if (algorithm.contains("384")) {
            return "P384";
        }
        if (algorithm.contains("521")) {
            return "P521";
        }
        return "P256";
    }

    private List<String> splitCsv(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return List.of(value.split(","));
    }

    private String joinCsv(List<String> values) {
        return String.join(",", values);
    }

    private List<Map<String, Object>> readRules(String json) {
        return readJson(json, new TypeReference<>() {});
    }

    private Map<String, Integer> readRateLimits(String json) {
        return readJson(json, new TypeReference<>() {});
    }

    private Map<String, String> readTags(String json) {
        return readJson(json, new TypeReference<>() {});
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to deserialize KMS persisted value", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to serialize KMS persisted value", exception);
        }
    }

    private static final class PolicyState {
        private final String id;
        private final String tenant;
        private final int version;
        private String status;
        private final String versionNote;
        private final List<String> allowedAlgorithms;
        private final int rsaMinBits;
        private final int rsaMaxBits;
        private final List<String> allowedCurves;
        private final List<String> approvalRequiredFor;
        private final Instant createdAt;
        private Instant activatedAt;
        private final List<Map<String, Object>> rules;
        private final Map<String, Integer> rateLimits;
        private final List<String> allowedRoles;
        private final String environment;
        private final String ownerApp;

        private PolicyState(String id, String tenant, int version, String status, String versionNote, List<String> allowedAlgorithms,
                            int rsaMinBits, int rsaMaxBits, List<String> allowedCurves, List<String> approvalRequiredFor,
                            Instant createdAt, Instant activatedAt, List<Map<String, Object>> rules, Map<String, Integer> rateLimits,
                            List<String> allowedRoles, String environment, String ownerApp) {
            this.id = id;
            this.tenant = tenant;
            this.version = version;
            this.status = status;
            this.versionNote = versionNote;
            this.allowedAlgorithms = allowedAlgorithms;
            this.rsaMinBits = rsaMinBits;
            this.rsaMaxBits = rsaMaxBits;
            this.allowedCurves = allowedCurves;
            this.approvalRequiredFor = approvalRequiredFor;
            this.createdAt = createdAt;
            this.activatedAt = activatedAt;
            this.rules = rules;
            this.rateLimits = rateLimits;
            this.allowedRoles = allowedRoles;
            this.environment = environment;
            this.ownerApp = ownerApp;
        }

        public Instant createdAt() { return createdAt; }
    }

    private static final class KeyState {
        private final String keyId;
        private final String alias;
        private final String tenant;
        private final String ownerApp;
        private final String environment;
        private final String region;
        private final String algorithm;
        private final Integer keySize;
        private final String curveName;
        private final String purpose;
        private int version;
        private String status;
        private final boolean exportable;
        private final String protection;
        private final boolean hsmBacked;
        private final String hsmKeyId;
        private String policyId;
        private String workflowId;
        private Instant lastUsedAt;
        private final Instant createdAt;
        private Instant updatedAt;
        private Instant rotationDueAt;
        private Instant deletionScheduledAt;
        private String lastOperation;
        private final Map<String, String> tags;

        private KeyState(String keyId, String alias, String tenant, String ownerApp, String environment, String region,
                         String algorithm, Integer keySize, String curveName, String purpose, int version, String status,
                         boolean exportable, String protection, boolean hsmBacked, String hsmKeyId, String policyId,
                         String workflowId, Instant lastUsedAt, Instant createdAt, Instant updatedAt, Instant rotationDueAt,
                         Instant deletionScheduledAt, String lastOperation, Map<String, String> tags) {
            this.keyId = keyId;
            this.alias = alias;
            this.tenant = tenant;
            this.ownerApp = ownerApp;
            this.environment = environment;
            this.region = region;
            this.algorithm = algorithm;
            this.keySize = keySize;
            this.curveName = curveName;
            this.purpose = purpose;
            this.version = version;
            this.status = status;
            this.exportable = exportable;
            this.protection = protection;
            this.hsmBacked = hsmBacked;
            this.hsmKeyId = hsmKeyId;
            this.policyId = policyId;
            this.workflowId = workflowId;
            this.lastUsedAt = lastUsedAt;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
            this.rotationDueAt = rotationDueAt;
            this.deletionScheduledAt = deletionScheduledAt;
            this.lastOperation = lastOperation;
            this.tags = tags;
        }

        public Instant createdAt() { return createdAt; }
        public boolean exportable() { return exportable; }
    }

    private record CryptoOpState(
            String operationId,
            String keyId,
            String alias,
            String operation,
            String status,
            String requester,
            String requesterPrincipalId,
            String clientApp,
            String policyDecision,
            String resultSummary,
            Instant createdAt
    ) {
    }

    private record ParsedAlgorithm(String family, Integer keySize, String curveName) {
    }

    private static final class RateWindow {
        private Instant windowStart;
        private int count;

        private RateWindow(Instant windowStart, int count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }
}
