package com.example.demo.clm;

import com.example.demo.audit.AuditLogService;
import com.example.demo.ca.CaService;
import com.example.demo.config.PlatformProperties;
import com.example.demo.kms.CertificateIssueRequest;
import com.example.demo.kms.CertificateIssueResponse;
import com.example.demo.kms.KmsService;
import com.example.demo.revocation.CrlPublisher;
import com.example.demo.revocation.OcspPublisher;
import com.example.demo.shared.IdFactory;
import com.example.demo.shared.PrincipalEntity;
import com.example.demo.shared.PrincipalService;
import com.example.demo.workflow.ApprovalWorkflowService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class EnrollmentService {

    private static final String DEFAULT_KMS_SIGNING_KEY = "key_seed_001";

    private final IdFactory idFactory;
    private final CaService caService;
    private final KmsService kmsService;
    private final ApprovalWorkflowService approvalWorkflowService;
    private final OcspPublisher ocspPublisher;
    private final CrlPublisher crlPublisher;
    private final AuditLogService auditLogService;
    private final PlatformProperties platformProperties;
    private final PrincipalService principalService;
    private final EnrollmentRequestRepository enrollmentRequestRepository;
    private final CertificateRepository certificateRepository;
    private final PendingCertificateOperationRepository pendingCertificateOperationRepository;

    public EnrollmentService(IdFactory idFactory,
                             CaService caService,
                             KmsService kmsService,
                             ApprovalWorkflowService approvalWorkflowService,
                             OcspPublisher ocspPublisher,
                             CrlPublisher crlPublisher,
                             AuditLogService auditLogService,
                             PlatformProperties platformProperties,
                             PrincipalService principalService,
                             EnrollmentRequestRepository enrollmentRequestRepository,
                             CertificateRepository certificateRepository,
                             PendingCertificateOperationRepository pendingCertificateOperationRepository) {
        this.idFactory = idFactory;
        this.caService = caService;
        this.kmsService = kmsService;
        this.approvalWorkflowService = approvalWorkflowService;
        this.ocspPublisher = ocspPublisher;
        this.crlPublisher = crlPublisher;
        this.auditLogService = auditLogService;
        this.platformProperties = platformProperties;
        this.principalService = principalService;
        this.enrollmentRequestRepository = enrollmentRequestRepository;
        this.certificateRepository = certificateRepository;
        this.pendingCertificateOperationRepository = pendingCertificateOperationRepository;
    }

    @Transactional
    public IssueCertificateResponse issue(IssueCertificateRequest request) {
        if (!caService.profileExists(request.profileId())) {
            throw new IllegalArgumentException("Profile does not exist: " + request.profileId());
        }
        validateCsr(request.csrPem());
        validateProofOfPossession(request.proof(), request.csrPem());
        String kmsKeyId = resolveKmsKey(request.kmsKeyId());
        kmsService.validateCertificateEnrollment(kmsKeyId, request.requester());
        PrincipalEntity requesterPrincipal = principalService.resolveOrCreate(request.requester());
        String proofChallenge = requireProofChallenge(request.proof());
        String proofValue = requireProofValue(request.proof());

        String requestId = idFactory.next("req");
        EnrollmentRequestEntity state = new EnrollmentRequestEntity(
                requestId,
                request.deviceId(),
                request.profileId(),
                request.requester(),
                requesterPrincipal.getPrincipalId(),
                kmsKeyId,
                request.csrPem(),
                proofChallenge,
                proofValue,
                "REQUESTED",
                null,
                Instant.now(),
                null,
                null
        );
        enrollmentRequestRepository.save(state);
        auditLogService.append(request.requester(), "ISSUE_REQUEST_CREATED", "ENROLLMENT_REQUEST", requestId, request.deviceId());
        auditLogService.append(request.requester(), "PROOF_OF_POSSESSION_VALIDATED", "ENROLLMENT_REQUEST", requestId, "kmsKeyId=" + kmsKeyId);
        auditLogService.append(request.requester(), "KMS_POLICY_VALIDATED", "ENROLLMENT_REQUEST", requestId, "kmsKeyId=" + kmsKeyId);

        boolean approvalRequired = !Boolean.FALSE.equals(request.approvalRequired());
        if (!approvalRequired) {
            issueCertificateForRequest(state, "SYSTEM_AUTO_APPROVAL");
            return new IssueCertificateResponse(requestId, state.getState(), List.of("VIEW_CERTIFICATE", "RENEW", "REKEY", "SUSPEND", "REVOKE"));
        }

        state.setState("PENDING_APPROVAL");
        state.setWorkflowId(approvalWorkflowService.createWorkflow(
                "ENROLLMENT_REQUEST",
                requestId,
                "APPROVE_ISSUANCE",
                1,
                List.of("PKI_ADMIN", "SECURITY_OFFICER"),
                () -> issueCertificateForRequest(requireRequest(requestId), "WORKFLOW_APPROVAL")
        ).workflowId());
        enrollmentRequestRepository.save(state);
        auditLogService.append(request.requester(), "ISSUE_REQUEST_PENDING_APPROVAL", "ENROLLMENT_REQUEST", requestId, "workflowId=" + state.getWorkflowId());
        return new IssueCertificateResponse(requestId, state.getState(), List.of("APPROVE", "REJECT"));
    }

    public RequestStateResponse requestState(String requestId) {
        EnrollmentRequestEntity state = requireRequest(requestId);
        refreshExpiry(state.getCertificateSerial());
        return toRequestResponse(state);
    }

    public List<RequestStateResponse> requests() {
        enrollmentRequestRepository.findAll().forEach(request -> refreshExpiry(request.getCertificateSerial()));
        return enrollmentRequestRepository.findAll().stream()
                .sorted(Comparator.comparing(EnrollmentRequestEntity::getCreatedAt).reversed())
                .map(this::toRequestResponse)
                .toList();
    }

    public ClmSummaryResponse summary() {
        certificateRepository.findAll().forEach(certificate -> refreshExpiry(certificate.getSerial()));
        List<EnrollmentRequestEntity> requests = enrollmentRequestRepository.findAll();
        List<CertificateEntity> certificates = certificateRepository.findAll();
        long totalRequests = requests.size();
        long pendingRequests = requests.stream().filter(request -> "PENDING_APPROVAL".equals(request.getState())).count();
        long issuedRequests = requests.stream().filter(request -> List.of("ISSUED", "ACTIVE").contains(request.getState())).count();
        long totalCertificates = certificates.size();
        long activeCertificates = certificates.stream().filter(cert -> "ACTIVE".equals(cert.getStatus())).count();
        long revokedCertificates = certificates.stream().filter(cert -> "REVOKED".equals(cert.getStatus())).count();
        long nonActiveCertificates = certificates.stream().filter(cert -> !"ACTIVE".equals(cert.getStatus())).count();
        return new ClmSummaryResponse(totalRequests, pendingRequests, issuedRequests, totalCertificates, activeCertificates, revokedCertificates, nonActiveCertificates);
    }

    @Transactional
    public ApprovalResponse approve(String requestId) {
        EnrollmentRequestEntity state = requireRequest(requestId);
        if (!List.of("PENDING_APPROVAL", "REQUESTED").contains(state.getState())) {
            throw new IllegalArgumentException("Request " + requestId + " is not awaiting approval");
        }
        issueCertificateForRequest(state, "MANUAL_APPROVAL");
        return new ApprovalResponse(requestId, state.getCertificateSerial(), state.getState(), "Certificate issued and activated");
    }

    @Transactional
    public OperationResponse revoke(StateChangeRequest request) {
        CertificateEntity certificate = requireCertificate(request.certificateSerial());
        if ("REVOKED".equals(certificate.getStatus())) {
            throw new IllegalArgumentException("Certificate is already revoked");
        }

        String operationId = idFactory.next("op");
        pendingCertificateOperationRepository.save(new PendingCertificateOperationEntity(
                operationId,
                request.certificateSerial(),
                "REVOKED",
                request.reason(),
                request.requestedBy(),
                principalService.resolveOrCreate(request.requestedBy()).getPrincipalId(),
                request.comment(),
                null,
                null,
                null
        ));
        ApprovalWorkflowService.WorkflowView workflow = approvalWorkflowService.createDualControlWorkflow(
                "CERTIFICATE",
                request.certificateSerial(),
                "REVOKE_CERTIFICATE",
                () -> finalizeRevocation(operationId)
        );
        certificate.setLastOperation("REVOCATION_REQUESTED");
        certificate.setLastOperationAt(Instant.now());
        certificateRepository.save(certificate);
        auditLogService.append(request.requestedBy(), "REVOCATION_REQUESTED", "CERTIFICATE", request.certificateSerial(), "workflowId=" + workflow.workflowId());
        return new OperationResponse(operationId, "PENDING_APPROVAL", workflow.workflowId(), new PropagationResponse("PENDING_APPROVAL", "PENDING_APPROVAL"), "Dual control is required before revocation is published");
    }

    @Transactional
    public OperationResponse suspend(StateChangeRequest request) {
        return updateCertificateState(request.certificateSerial(), "SUSPENDED", request.reason(), request.requestedBy(), false);
    }

    @Transactional
    public OperationResponse activate(StateChangeRequest request) {
        return updateCertificateState(request.certificateSerial(), "ACTIVE", request.reason(), request.requestedBy(), false);
    }

    @Transactional
    public OperationResponse renew(RenewRequest request) {
        CertificateEntity certificate = requireCertificate(request.certificateSerial());
        if (!"ACTIVE".equals(certificate.getStatus())) {
            throw new IllegalArgumentException("Only ACTIVE certificates can be renewed");
        }

        String newSerial = idFactory.next("cert");
        certificate.setPreviousStatus(certificate.getStatus());
        certificate.setStatus("RENEWED");
        certificate.setLastOperation("CERTIFICATE_RENEWED");
        certificate.setLastOperationAt(Instant.now());
        certificateRepository.save(certificate);

        CertificateEntity renewedCertificate = new CertificateEntity(
                newSerial,
                certificate.getDeviceId(),
                certificate.getRequestId(),
                "ACTIVE",
                "RENEWED",
                Instant.now(),
                Instant.now().plus(730, ChronoUnit.DAYS),
                "RENEW_ISSUED",
                Instant.now(),
                certificate.getKmsKeyId(),
                certificate.getCertificatePem()
        );
        certificateRepository.save(renewedCertificate);
        auditLogService.append(request.requestedBy(), "CERTIFICATE_RENEWED", "CERTIFICATE", request.certificateSerial(), "replacementSerial=" + newSerial);
        auditLogService.append(request.requestedBy(), "CERTIFICATE_ACTIVATED", "CERTIFICATE", newSerial, "renewedFrom=" + request.certificateSerial());
        return new OperationResponse(idFactory.next("op"), "COMPLETED", null, new PropagationResponse("NOT_REQUIRED", "SCHEDULED_" + platformProperties.crlScheduleHours() + "H"), "Renewed certificate issued with the same key as serial " + newSerial);
    }

    @Transactional
    public OperationResponse rekey(RekeyRequest request) {
        CertificateEntity certificate = requireCertificate(request.certificateSerial());
        if (!"ACTIVE".equals(certificate.getStatus())) {
            throw new IllegalArgumentException("Only ACTIVE certificates can be rekeyed");
        }

        validateCsr(request.newCsrPem());
        validateProofOfPossession(request.proof(), request.newCsrPem());
        String kmsKeyId = resolveKmsKey(request.kmsKeyId() == null ? certificate.getKmsKeyId() : request.kmsKeyId());
        kmsService.validateCertificateEnrollment(kmsKeyId, request.requestedBy());

        String newSerial = idFactory.next("cert");
        certificate.setPreviousStatus(certificate.getStatus());
        certificate.setStatus("REKEYED");
        certificate.setLastOperation("CERTIFICATE_REKEYED");
        certificate.setLastOperationAt(Instant.now());
        certificateRepository.save(certificate);

        CertificateEntity rekeyedCertificate = new CertificateEntity(
                newSerial,
                certificate.getDeviceId(),
                certificate.getRequestId(),
                "ACTIVE",
                "REKEYED",
                Instant.now(),
                Instant.now().plus(730, ChronoUnit.DAYS),
                "REKEY_ISSUED",
                Instant.now(),
                kmsKeyId,
                "REKEYED_FROM_" + request.certificateSerial()
        );
        certificateRepository.save(rekeyedCertificate);
        auditLogService.append(request.requestedBy(), "CERTIFICATE_REKEYED", "CERTIFICATE", request.certificateSerial(), "replacementSerial=" + newSerial + ",kmsKeyId=" + kmsKeyId);
        auditLogService.append(request.requestedBy(), "CERTIFICATE_ACTIVATED", "CERTIFICATE", newSerial, "rekeyedFrom=" + request.certificateSerial());
        return new OperationResponse(idFactory.next("op"), "COMPLETED", null, new PropagationResponse("NOT_REQUIRED", "SCHEDULED_" + platformProperties.crlScheduleHours() + "H"), "Rekeyed certificate issued with new key serial " + newSerial);
    }

    public long certificateCount() {
        return certificateRepository.count();
    }

    public long pendingApprovalCount() {
        return enrollmentRequestRepository.findAll().stream().filter(request -> "PENDING_APPROVAL".equals(request.getState())).count();
    }

    public List<CertificateInventoryResponse> inventory() {
        certificateRepository.findAll().forEach(certificate -> refreshExpiry(certificate.getSerial()));
        return certificateRepository.findAll().stream()
                .sorted(Comparator.comparing(CertificateEntity::getIssuedAt).reversed())
                .map(cert -> new CertificateInventoryResponse(
                        cert.getSerial(),
                        cert.getDeviceId(),
                        cert.getRequestId(),
                        cert.getStatus(),
                        cert.getPreviousStatus(),
                        cert.getIssuedAt(),
                        cert.getExpiresAt()
                ))
                .toList();
    }

    public List<Map<String, Object>> issuanceRows() {
        certificateRepository.findAll().forEach(certificate -> refreshExpiry(certificate.getSerial()));
        return certificateRepository.findAll().stream()
                .map(cert -> Map.<String, Object>of(
                        "timestamp", cert.getIssuedAt(),
                        "certificateSerial", cert.getSerial(),
                        "status", cert.getStatus(),
                        "deviceId", cert.getDeviceId(),
                        "profile", "p_ota_client",
                        "tenant", "t_oem_a",
                        "ca", "ca_root_offline"
                ))
                .toList();
    }

    public CertificateDetailResponse certificate(String serial) {
        CertificateEntity certificate = requireCertificate(serial);
        refreshExpiry(serial);
        return new CertificateDetailResponse(
                certificate.getSerial(),
                certificate.getDeviceId(),
                certificate.getRequestId(),
                certificate.getStatus(),
                certificate.getPreviousStatus(),
                certificate.getIssuedAt(),
                certificate.getExpiresAt(),
                certificate.getLastOperation(),
                certificate.getLastOperationAt()
        );
    }

    public List<CertificateHistoryEventResponse> certificateHistory(String serial) {
        requireCertificate(serial);
        return auditLogService.readForResource(serial).stream()
                .filter(record -> "CERTIFICATE".equals(record.resourceType()))
                .sorted(Comparator.comparing(AuditLogService.AuditRecordView::timestamp).reversed())
                .map(record -> new CertificateHistoryEventResponse(record.timestamp(), record.actor(), record.action(), record.details()))
                .toList();
    }

    public CrlGenerationResponse generateAdhocCrl() {
        CrlPublisher.PublicationStatus status = crlPublisher.generateAdhoc("manual-ui-trigger");
        auditLogService.append("clm.operator", "CRL_GENERATED_ADHOC", "CRL", "current", status.note());
        return new CrlGenerationResponse("ADHOC", status.status(), status.note());
    }

    @Transactional
    void issueCertificateForRequest(EnrollmentRequestEntity state, String actor) {
        if (List.of("ISSUED", "ACTIVE").contains(state.getState()) && state.getCertificateSerial() != null) {
            return;
        }
        state.setState("APPROVED");
        auditLogService.append(actor, "ISSUE_REQUEST_APPROVED", "ENROLLMENT_REQUEST", state.getRequestId(), state.getDeviceId());

        CertificateIssueResponse issued = kmsService.issueCertificate(new CertificateIssueRequest(
                state.getKmsKeyId(),
                "CN=" + state.getDeviceId() + ",O=OEM-A",
                "CN=OTA Signing CA,O=OEM-A",
                actor,
                "clm",
                List.of("DNS:" + state.getDeviceId() + ".oem-a.example"),
                Map.of("profileId", state.getProfileId(), "requestId", state.getRequestId())
        ));

        String serial = issued.serialNumber();
        state.setCertificateSerial(serial);
        state.setState("ISSUED");
        CertificateEntity certificate = new CertificateEntity(
                serial,
                state.getDeviceId(),
                state.getRequestId(),
                "ACTIVE",
                "ISSUED",
                issued.issuedAt(),
                issued.validUntil(),
                "CERTIFICATE_ISSUED",
                Instant.now(),
                state.getKmsKeyId(),
                issued.certificatePem()
        );
        certificateRepository.save(certificate);
        state.setState("ACTIVE");
        state.setApprovedAt(Instant.now());
        enrollmentRequestRepository.save(state);
        auditLogService.append(actor, "CERTIFICATE_ISSUED", "CERTIFICATE", serial, "requestId=" + state.getRequestId());
        auditLogService.append(actor, "CERTIFICATE_ACTIVATED", "CERTIFICATE", serial, "requestId=" + state.getRequestId());
    }

    private void validateCsr(String csrPem) {
        if (csrPem == null || !csrPem.contains("BEGIN CERTIFICATE REQUEST")) {
            throw new IllegalArgumentException("CSR PEM must contain a PKCS#10 certificate request");
        }
    }

    private void validateProofOfPossession(Map<String, String> proof, String csrPem) {
        if (proof == null) {
            throw new IllegalArgumentException("Proof-of-possession requires challenge and signature values");
        }
        String challenge = requireProofChallenge(proof);
        String proofValue = requireProofValue(proof);
        if (challenge.isBlank() || proofValue.isBlank()) {
            throw new IllegalArgumentException("Proof-of-possession requires challenge and signature values");
        }
        boolean demoChallengeResponse = "challengeResponse".equalsIgnoreCase(String.valueOf(proof.get("type")))
                && "ok".equalsIgnoreCase(proofValue.trim());
        if (!demoChallengeResponse && !proofValue.contains(challenge) && !csrPem.contains(challenge)) {
            throw new IllegalArgumentException("Proof-of-possession validation failed for the CSR");
        }
    }

    private String requireProofChallenge(Map<String, String> proof) {
        String challenge = proof.get("challenge");
        if (challenge == null || challenge.isBlank()) {
            throw new IllegalArgumentException("Proof-of-possession requires challenge and signature values");
        }
        return challenge;
    }

    private String requireProofValue(Map<String, String> proof) {
        String signature = proof.get("signature");
        if (signature != null && !signature.isBlank()) {
            return signature;
        }
        String response = proof.get("response");
        if (response != null && !response.isBlank()) {
            return response;
        }
        throw new IllegalArgumentException("Proof-of-possession requires challenge and signature values");
    }

    private String resolveKmsKey(String kmsKeyId) {
        return kmsKeyId == null || kmsKeyId.isBlank() ? DEFAULT_KMS_SIGNING_KEY : kmsKeyId;
    }

    @Transactional
    private OperationResponse updateCertificateState(String serial, String state, String reason, String requestedBy, boolean publishCrl) {
        CertificateEntity certificate = requireCertificate(serial);
        refreshExpiry(serial);
        if ("REVOKED".equals(certificate.getStatus()) || "EXPIRED".equals(certificate.getStatus())) {
            throw new IllegalArgumentException("Certificate " + serial + " cannot move from " + certificate.getStatus());
        }
        certificate.setPreviousStatus(certificate.getStatus());
        certificate.setStatus(state);
        certificate.setLastOperation("CERTIFICATE_STATE_CHANGED");
        certificate.setLastOperationAt(Instant.now());
        certificateRepository.save(certificate);
        OcspPublisher.PublicationStatus ocsp = ocspPublisher.publishStatus(serial, state, reason);
        String crlStatus = publishCrl ? crlPublisher.publishEntry(serial, state, reason).status() : "NOT_REQUIRED";
        auditLogService.append(requestedBy, "CERTIFICATE_STATE_CHANGED", "CERTIFICATE", serial, state + ":" + reason);
        return new OperationResponse(idFactory.next("op"), "COMPLETED", null, new PropagationResponse(ocsp.status(), crlStatus), reason);
    }

    @Transactional
    void finalizeRevocation(String operationId) {
        PendingCertificateOperationEntity operation = pendingCertificateOperationRepository.findById(operationId)
                .orElseThrow(() -> new IllegalStateException("Missing pending operation " + operationId));
        CertificateEntity certificate = requireCertificate(operation.getCertificateSerial());
        certificate.setPreviousStatus(certificate.getStatus());
        certificate.setStatus(operation.getTargetState());
        certificate.setLastOperation("REVOCATION_COMPLETED");
        certificate.setLastOperationAt(Instant.now());
        certificateRepository.save(certificate);
        OcspPublisher.PublicationStatus ocsp = ocspPublisher.publishStatus(operation.getCertificateSerial(), operation.getTargetState(), operation.getReason());
        CrlPublisher.PublicationStatus entry = crlPublisher.publishEntry(operation.getCertificateSerial(), operation.getTargetState(), operation.getReason());
        CrlPublisher.PublicationStatus adhoc = crlPublisher.generateAdhoc("revocation-" + operation.getCertificateSerial());
        pendingCertificateOperationRepository.deleteById(operationId);
        auditLogService.append(operation.getRequestedBy(), "REVOCATION_COMPLETED", "CERTIFICATE", operation.getCertificateSerial(), "ocsp=" + ocsp.status() + ",crl=" + entry.status() + ",adhoc=" + adhoc.status());
    }

    private RequestStateResponse toRequestResponse(EnrollmentRequestEntity state) {
        return new RequestStateResponse(
                state.getRequestId(),
                state.getState(),
                state.getDeviceId(),
                state.getProfileId(),
                state.getRequester(),
                state.getCertificateSerial(),
                state.getCreatedAt()
        );
    }

    private EnrollmentRequestEntity requireRequest(String requestId) {
        return enrollmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown request: " + requestId));
    }

    private CertificateEntity requireCertificate(String serial) {
        return certificateRepository.findById(serial)
                .orElseThrow(() -> new IllegalArgumentException("Unknown certificate: " + serial));
    }

    private void refreshExpiry(String serial) {
        if (serial == null) {
            return;
        }
        certificateRepository.findById(serial).ifPresent(certificate -> {
            if (certificate.getExpiresAt().isBefore(Instant.now()) && !"REVOKED".equals(certificate.getStatus())) {
                certificate.setPreviousStatus(certificate.getStatus());
                certificate.setStatus("EXPIRED");
                certificate.setLastOperation("CERTIFICATE_EXPIRED");
                certificate.setLastOperationAt(Instant.now());
                certificateRepository.save(certificate);
            }
        });
    }
}
