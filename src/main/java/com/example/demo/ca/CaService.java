package com.example.demo.ca;

import com.example.demo.audit.AuditLogService;
import com.example.demo.ca.provider.CertificateAuthorityProvider;
import com.example.demo.shared.IdFactory;
import com.example.demo.workflow.ApprovalWorkflowService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class CaService {

    private final IdFactory idFactory;
    private final CertificateAuthorityProvider certificateAuthorityProvider;
    private final ApprovalWorkflowService approvalWorkflowService;
    private final AuditLogService auditLogService;
    private final CertificateAuthorityRepository certificateAuthorityRepository;
    private final CertificateProfileRepository certificateProfileRepository;
    private final ObjectMapper objectMapper;

    public CaService(IdFactory idFactory,
                     CertificateAuthorityProvider certificateAuthorityProvider,
                     ApprovalWorkflowService approvalWorkflowService,
                     AuditLogService auditLogService,
                     CertificateAuthorityRepository certificateAuthorityRepository,
                     CertificateProfileRepository certificateProfileRepository,
                     ObjectMapper objectMapper) {
        this.idFactory = idFactory;
        this.certificateAuthorityProvider = certificateAuthorityProvider;
        this.approvalWorkflowService = approvalWorkflowService;
        this.auditLogService = auditLogService;
        this.certificateAuthorityRepository = certificateAuthorityRepository;
        this.certificateProfileRepository = certificateProfileRepository;
        this.objectMapper = objectMapper;
        bootstrapIfEmpty();
    }

    public List<CaSummaryResponse> listAuthorities() {
        return certificateAuthorityRepository.findAll().stream()
                .map(this::toAuthority)
                .sorted(Comparator.comparing(CertificateAuthority::createdAt))
                .map(this::toResponse)
                .toList();
    }

    public CaOverviewResponse summary() {
        List<CertificateAuthority> cas = certificateAuthorityRepository.findAll().stream().map(this::toAuthority).toList();
        long totalAuthorities = cas.size();
        long offlineRoots = cas.stream().filter(ca -> "ROOT".equals(ca.type())).count();
        long issuingAuthorities = cas.stream().filter(ca -> List.of("ISSUING", "INTERMEDIATE").contains(ca.type())).count();
        long pendingApprovalAuthorities = cas.stream().filter(ca -> ca.status().contains("PENDING")).count();
        long publishedChains = cas.stream().filter(ca -> "PUBLISHED".equals(ca.chainStatus())).count();
        long unpublishedChains = cas.stream().filter(ca -> !"PUBLISHED".equals(ca.chainStatus())).count();
        long keyRotationPending = cas.stream().filter(ca -> ca.status().contains("KEY_ROTATION")).count();
        return new CaOverviewResponse(totalAuthorities, offlineRoots, issuingAuthorities, pendingApprovalAuthorities, publishedChains, unpublishedChains, keyRotationPending);
    }

    public CaSummaryResponse authority(String caId) {
        return toResponse(requireCa(caId));
    }

    public List<CaHistoryEventResponse> history(String caId) {
        requireCa(caId);
        return auditLogService.readForResource(caId).stream()
                .filter(record -> "CA".equals(record.resourceType()))
                .sorted(Comparator.comparing(AuditLogService.AuditRecordView::timestamp).reversed())
                .map(record -> new CaHistoryEventResponse(record.timestamp(), record.actor(), record.action(), record.details()))
                .toList();
    }

    @Transactional
    public CreateCaResponse createRootCa(CreateRootCaRequest request) {
        String caId = idFactory.next("ca");
        Instant now = Instant.now();
        CertificateAuthority authority = new CertificateAuthority(
                caId, "ROOT", request.name(), request.region(), "OFFLINE_PENDING_CEREMONY", "CEREMONY_ONLY",
                request.hsmKeyLabel(), null, request.name(), null, null, request.subjectDN(),
                "CREATE_ROOT_CA_REQUESTED", now, now
        );
        saveAuthority(authority);
        ApprovalWorkflowService.WorkflowView workflow = approvalWorkflowService.createDualControlWorkflow(
                "CA", caId, "CREATE_ROOT_CA", () -> finalizeRootCaCreation(caId, request.ceremonyOwner())
        );
        authority.workflowId = workflow.workflowId();
        saveAuthority(authority);
        auditLogService.append(request.ceremonyOwner(), "CREATE_ROOT_CA_REQUESTED", "CA", caId, request.name());
        return new CreateCaResponse(caId, authority.status(), authority.workflowId(), authority.csrPem(), "Offline root CA requested and awaiting ceremony approval");
    }

    @Transactional
    public CreateCaResponse createSubCa(CreateSubCaRequest request) {
        CertificateAuthority parent = requireCa(request.parentCaId());
        if (!"ROOT".equals(parent.type())) {
            throw new IllegalArgumentException("Sub-CA parent must be a ROOT CA");
        }
        if (!"ISSUING".equals(request.type())) {
            throw new IllegalArgumentException("Supported CA hierarchy is ROOT -> ISSUING");
        }

        String caId = idFactory.next("ca");
        Instant now = Instant.now();
        CertificateAuthority authority = new CertificateAuthority(
                caId,
                request.type(),
                request.name(),
                request.region(),
                "PENDING_APPROVAL",
                "NOT_PUBLISHED",
                request.hsmKeyLabel(),
                parent.id(),
                parent.hierarchyPath() + " -> " + request.name(),
                null,
                simulatedSubCaCsr(caId, request.hsmKeyLabel(), request.name()),
                request.subjectDN(),
                "CREATE_SUB_CA_REQUESTED",
                now,
                now
        );
        saveAuthority(authority);
        ApprovalWorkflowService.WorkflowView workflow = approvalWorkflowService.createDualControlWorkflow(
                "CA", caId, "CREATE_SUB_CA", () -> finalizeSubCaCreation(caId)
        );
        authority.workflowId = workflow.workflowId();
        saveAuthority(authority);
        auditLogService.append("SYSTEM", "CREATE_SUB_CA_REQUESTED", "CA", caId, request.name());
        return new CreateCaResponse(caId, authority.status(), authority.workflowId(), authority.csrPem(), "Awaiting dual approval before CSR preparation");
    }

    @Transactional
    public CaActionResponse publishChain(String caId) {
        CertificateAuthority authority = requireCa(caId);
        CertificateAuthorityProvider.ChainPublication result = certificateAuthorityProvider.publishChain(caId);
        authority.chainStatus = result.status();
        authority.lastAction = "PUBLISH_CHAIN";
        authority.lastActionAt = Instant.now();
        saveAuthority(authority);
        auditLogService.append("SYSTEM", "PUBLISH_CHAIN", "CA", caId, result.endpoint());
        return new CaActionResponse(caId, result.status(), result.note());
    }

    @Transactional
    public CaActionResponse rotateKey(String caId) {
        CertificateAuthority authority = requireCa(caId);
        ApprovalWorkflowService.WorkflowView workflow = approvalWorkflowService.createDualControlWorkflow(
                "CA", caId, "ROTATE_KEY", () -> finalizeKeyRotation(caId)
        );
        authority.workflowId = workflow.workflowId();
        authority.status = "KEY_ROTATION_PENDING_APPROVAL";
        authority.lastAction = "ROTATE_KEY_REQUESTED";
        authority.lastActionAt = Instant.now();
        saveAuthority(authority);
        auditLogService.append("SYSTEM", "ROTATE_KEY_REQUESTED", "CA", caId, "workflowId=" + workflow.workflowId());
        return new CaActionResponse(caId, authority.status, "Awaiting dual approval through workflow " + workflow.workflowId());
    }

    public List<ProfileResponse> listProfiles() {
        return certificateProfileRepository.findAll().stream()
                .map(this::toProfile)
                .sorted(Comparator.comparing(CertificateProfile::updatedAt).reversed())
                .map(this::toProfileResponse)
                .toList();
    }

    public ProfileResponse profile(String id) {
        return toProfileResponse(requireProfile(id));
    }

    @Transactional
    public ProfileResponse createOrUpdateProfile(ProfileRequest request) {
        List<String> violations = collectProfileViolations(request);
        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(String.join(", ", violations));
        }
        CertificateProfile existing = request.profileId() == null || request.profileId().isBlank() ? null : findProfile(request.profileId());
        String profileId = existing == null ? idFactory.next("p") : existing.id();
        int version = existing == null ? 1 : existing.version() + 1;
        Instant createdAt = existing == null ? Instant.now() : existing.createdAt();
        CertificateProfile profile = new CertificateProfile(
                profileId, request.name(), request.usage(), request.keyAlgorithm(), request.validityDays(),
                version, "DRAFT", createdAt, Instant.now(), request.eku(), request.extensions()
        );
        saveProfile(profile);
        auditLogService.append("pki.admin", "PROFILE_SAVED", "CA_PROFILE", profileId, "version=" + version);
        return toProfileResponse(profile);
    }

    public ProfileValidationResponse validateProfile(ProfileRequest request) {
        List<String> rules = validationRulesForRequest(request);
        List<String> violations = collectProfileViolations(request);
        return new ProfileValidationResponse(violations.isEmpty(), rules, violations);
    }

    @Transactional
    public ProfileResponse publishProfile(String id) {
        CertificateProfile profile = requireProfile(id);
        profile.status = "PUBLISHED";
        profile.updatedAt = Instant.now();
        saveProfile(profile);
        auditLogService.append("pki.admin", "PROFILE_PUBLISHED", "CA_PROFILE", id, "version=" + profile.version);
        return toProfileResponse(profile);
    }

    @Transactional
    public ProfileResponse unpublishProfile(String id) {
        CertificateProfile profile = requireProfile(id);
        profile.status = "DRAFT";
        profile.updatedAt = Instant.now();
        saveProfile(profile);
        auditLogService.append("pki.admin", "PROFILE_UNPUBLISHED", "CA_PROFILE", id, "version=" + profile.version);
        return toProfileResponse(profile);
    }

    public boolean profileExists(String profileId) {
        return certificateProfileRepository.existsById(profileId);
    }

    public long authorityCount() {
        return certificateAuthorityRepository.count();
    }

    private List<String> collectProfileViolations(ProfileRequest request) {
        List<String> violations = new ArrayList<>();
        if (!List.of("CLIENT", "SERVER").contains(request.usage())) {
            violations.add("Usage must be CLIENT or SERVER");
        }
        if (!List.of("ECDSA_P256", "RSA_3072", "RSA_4096").contains(request.keyAlgorithm())) {
            violations.add("Key algorithm must be ECDSA_P256, RSA_3072, or RSA_4096");
        }
        if (!request.extensions().containsKey("keyUsage")) {
            violations.add("Extensions must include keyUsage");
        }
        if (!request.extensions().containsKey("ocsp")) {
            violations.add("Extensions must include ocsp");
        }
        if (!request.extensions().containsKey("crlDp")) {
            violations.add("Extensions must include crlDp");
        }
        if (!request.extensions().containsKey("basicConstraints")) {
            violations.add("Extensions must include basicConstraints");
        }
        if (request.eku() == null || request.eku().isEmpty()) {
            violations.add("Extended key usage must be present");
        }
        if (request.validityDays() > 3650) {
            violations.add("Validity days must be <= 3650");
        }
        Object keyUsage = request.extensions().get("keyUsage");
        if (!(keyUsage instanceof List<?> keyUsages) || keyUsages.isEmpty()) {
            violations.add("keyUsage extension must be a non-empty list");
        }
        return violations;
    }

    @Transactional
    void finalizeRootCaCreation(String caId, String ceremonyOwner) {
        CertificateAuthority authority = requireCa(caId);
        authority.status = "OFFLINE";
        authority.lastAction = "ROOT_CA_CEREMONY_APPROVED";
        authority.lastActionAt = Instant.now();
        saveAuthority(authority);
        auditLogService.append(ceremonyOwner, "ROOT_CA_CEREMONY_APPROVED", "CA", caId, "Offline root remains ceremony-bound");
    }

    @Transactional
    void finalizeSubCaCreation(String caId) {
        CertificateAuthority authority = requireCa(caId);
        CertificateAuthorityProvider.SubCaMaterial material = certificateAuthorityProvider.prepareSubCa(caId, authority.hsmKeyLabel(), authority.name());
        authority.csrPem = material.csrPem();
        authority.status = "PENDING_ROOT_SIGNATURE";
        authority.lastAction = "CREATE_SUB_CA_APPROVED";
        authority.lastActionAt = Instant.now();
        saveAuthority(authority);
        auditLogService.append("SYSTEM", "CREATE_SUB_CA_APPROVED", "CA", caId, material.note());
    }

    @Transactional
    void finalizeKeyRotation(String caId) {
        CertificateAuthority authority = requireCa(caId);
        CertificateAuthorityProvider.KeyRotationPlan result = certificateAuthorityProvider.requestKeyRotation(caId);
        authority.status = result.status();
        authority.lastAction = "ROTATE_KEY_APPROVED";
        authority.lastActionAt = Instant.now();
        saveAuthority(authority);
        auditLogService.append("SYSTEM", "ROTATE_KEY_APPROVED", "CA", caId, result.note());
    }

    private CertificateAuthority requireCa(String caId) {
        return certificateAuthorityRepository.findById(caId)
                .map(this::toAuthority)
                .orElseThrow(() -> new IllegalArgumentException("Unknown CA: " + caId));
    }

    private CertificateProfile requireProfile(String profileId) {
        CertificateProfile profile = findProfile(profileId);
        if (profile == null) {
            throw new IllegalArgumentException("Unknown profile: " + profileId);
        }
        return profile;
    }

    private CertificateProfile findProfile(String profileId) {
        return certificateProfileRepository.findById(profileId).map(this::toProfile).orElse(null);
    }

    private CaSummaryResponse toResponse(CertificateAuthority ca) {
        ApprovalWorkflowService.WorkflowView workflow = null;
        if (ca.workflowId() != null && !ca.workflowId().isBlank()) {
            try {
                workflow = approvalWorkflowService.workflow(ca.workflowId());
            } catch (IllegalArgumentException ignored) {
            }
        }

        int approvalsReceived = workflow == null ? 0 : workflow.approvals().size();
        int approvalsRequired = workflow == null ? 0 : workflow.requiredApprovals();
        String workflowStatus = workflow == null ? "NONE" : workflow.status();

        return new CaSummaryResponse(
                ca.id(), ca.type(), ca.name(), ca.region(), ca.status(), ca.chainStatus(), ca.hsmKeyLabel(),
                ca.parentCaId(), ca.hierarchyPath(), ca.workflowId(), workflowStatus, approvalsReceived,
                approvalsRequired, ca.csrPem(), ca.subjectDN(), ca.lastAction(), ca.lastActionAt(), ca.createdAt()
        );
    }

    private ProfileResponse toProfileResponse(CertificateProfile profile) {
        return new ProfileResponse(
                profile.id(), profile.name(), profile.usage(), profile.keyAlgorithm(), profile.validityDays(),
                profile.version(), profile.extensions(), profile.status(), validationRules(profile), profile.updatedAt()
        );
    }

    private List<String> validationRules(CertificateProfile profile) {
        return validationRulesForRequest(new ProfileRequest(
                profile.id(), profile.name(), profile.usage(), profile.keyAlgorithm(), profile.validityDays(),
                profile.eku, profile.extensions()
        ));
    }

    private List<String> validationRulesForRequest(ProfileRequest request) {
        return List.of(
                "RFC 5280 extensions are required",
                "basicConstraints must be present and valid",
                "keyUsage must be present and non-empty",
                "EKU must be defined",
                "CRL distribution point must be configured",
                "OCSP responder URL must be configured",
                "Allowed algorithms limited to approved key standards",
                "Validity must not exceed 3650 days"
        );
    }

    private String simulatedSubCaCsr(String caId, String hsmKeyLabel, String displayName) {
        return "-----BEGIN CERTIFICATE REQUEST-----\nSIMULATED-" + caId + "-" + hsmKeyLabel + "-" + displayName + "\n-----END CERTIFICATE REQUEST-----";
    }

    @Transactional
    private void bootstrapIfEmpty() {
        if (certificateAuthorityRepository.count() > 0 || certificateProfileRepository.count() > 0) {
            return;
        }
        Instant now = Instant.now();
        saveAuthority(new CertificateAuthority(
                "ca_root_offline", "ROOT", "Offline Root CA", "global", "OFFLINE", "CEREMONY_ONLY",
                "root_hsm_key", null, "Offline Root CA", null, null,
                Map.of("C", "IN", "O", "OEM-A", "CN", "Offline Root CA"), "BOOTSTRAPPED", now, now
        ));
        saveProfile(new CertificateProfile(
                "p_ota_client", "OTA-Client-P256", "CLIENT", "ECDSA_P256", 730, 1, "PUBLISHED",
                now, now, List.of("1.3.6.1.5.5.7.3.2"),
                Map.of(
                        "eku", List.of("1.3.6.1.5.5.7.3.2"),
                        "basicConstraints", "CA:false",
                        "keyUsage", List.of("digitalSignature", "keyAgreement"),
                        "crlDp", "https://pki.oem-a.example/crl/client.crl",
                        "ocsp", "https://pki.oem-a.example/ocsp"
                )
        ));
    }

    private CertificateAuthority toAuthority(CertificateAuthorityEntity entity) {
        return new CertificateAuthority(
                entity.getId(), entity.getType(), entity.getName(), entity.getRegion(), entity.getStatus(),
                entity.getChainStatus(), entity.getHsmKeyLabel(), entity.getParentCaId(), entity.getHierarchyPath(),
                entity.getWorkflowId(), entity.getCsrPem(), readSubjectDn(entity.getSubjectDnJson()),
                entity.getLastAction(), entity.getLastActionAt(), entity.getCreatedAt()
        );
    }

    private CertificateProfile toProfile(CertificateProfileEntity entity) {
        return new CertificateProfile(
                entity.getId(), entity.getName(), entity.getUsage(), entity.getKeyAlgorithm(), entity.getValidityDays(),
                entity.getVersion(), entity.getStatus(), entity.getCreatedAt(), entity.getUpdatedAt(),
                readJson(entity.getEkuJson(), new TypeReference<>() {}), readJson(entity.getExtensionsJson(), new TypeReference<>() {})
        );
    }

    private void saveAuthority(CertificateAuthority authority) {
        certificateAuthorityRepository.save(new CertificateAuthorityEntity(
                authority.id, authority.type, authority.name, authority.region, authority.status, authority.chainStatus,
                authority.hsmKeyLabel, authority.parentCaId, authority.hierarchyPath, authority.workflowId,
                authority.csrPem, writeJson(authority.subjectDN), authority.lastAction, authority.lastActionAt,
                authority.createdAt
        ));
    }

    private void saveProfile(CertificateProfile profile) {
        certificateProfileRepository.save(new CertificateProfileEntity(
                profile.id, profile.name, profile.usage, profile.keyAlgorithm, profile.validityDays, profile.version,
                profile.status, profile.createdAt, profile.updatedAt, writeJson(profile.eku), writeJson(profile.extensions)
        ));
    }

    private Map<String, String> readSubjectDn(String json) {
        return readJson(json, new TypeReference<>() {});
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to deserialize CA persisted value", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to serialize CA persisted value", exception);
        }
    }

    private static final class CertificateAuthority {
        private final String id;
        private final String type;
        private final String name;
        private final String region;
        private String status;
        private String chainStatus;
        private final String hsmKeyLabel;
        private final String parentCaId;
        private final String hierarchyPath;
        private String workflowId;
        private String csrPem;
        private final Map<String, String> subjectDN;
        private String lastAction;
        private Instant lastActionAt;
        private final Instant createdAt;

        private CertificateAuthority(String id, String type, String name, String region, String status, String chainStatus,
                                     String hsmKeyLabel, String parentCaId, String hierarchyPath, String workflowId,
                                     String csrPem, Map<String, String> subjectDN, String lastAction,
                                     Instant lastActionAt, Instant createdAt) {
            this.id = id;
            this.type = type;
            this.name = name;
            this.region = region;
            this.status = status;
            this.chainStatus = chainStatus;
            this.hsmKeyLabel = hsmKeyLabel;
            this.parentCaId = parentCaId;
            this.hierarchyPath = hierarchyPath;
            this.workflowId = workflowId;
            this.csrPem = csrPem;
            this.subjectDN = Map.copyOf(subjectDN);
            this.lastAction = lastAction;
            this.lastActionAt = lastActionAt;
            this.createdAt = createdAt;
        }

        public String id() { return id; }
        public String type() { return type; }
        public String name() { return name; }
        public String region() { return region; }
        public String status() { return status; }
        public String chainStatus() { return chainStatus; }
        public String hsmKeyLabel() { return hsmKeyLabel; }
        public String parentCaId() { return parentCaId; }
        public String hierarchyPath() { return hierarchyPath; }
        public String workflowId() { return workflowId; }
        public String csrPem() { return csrPem; }
        public Map<String, String> subjectDN() { return subjectDN; }
        public String lastAction() { return lastAction; }
        public Instant lastActionAt() { return lastActionAt; }
        public Instant createdAt() { return createdAt; }
    }

    private static final class CertificateProfile {
        private final String id;
        private final String name;
        private final String usage;
        private final String keyAlgorithm;
        private final int validityDays;
        private int version;
        private String status;
        private final Instant createdAt;
        private Instant updatedAt;
        private final List<String> eku;
        private final Map<String, Object> extensions;

        private CertificateProfile(String id, String name, String usage, String keyAlgorithm, int validityDays,
                                   int version, String status, Instant createdAt, Instant updatedAt,
                                   List<String> eku, Map<String, Object> extensions) {
            this.id = id;
            this.name = name;
            this.usage = usage;
            this.keyAlgorithm = keyAlgorithm;
            this.validityDays = validityDays;
            this.version = version;
            this.status = status;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
            this.eku = new ArrayList<>(eku);
            this.extensions = Map.copyOf(extensions);
        }

        public String id() { return id; }
        public String name() { return name; }
        public String usage() { return usage; }
        public String keyAlgorithm() { return keyAlgorithm; }
        public int validityDays() { return validityDays; }
        public int version() { return version; }
        public String status() { return status; }
        public Instant createdAt() { return createdAt; }
        public Instant updatedAt() { return updatedAt; }
        public Map<String, Object> extensions() { return extensions; }
    }
}
