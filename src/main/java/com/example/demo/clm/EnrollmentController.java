package com.example.demo.clm;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/ui/enroll/issue")
    public IssueCertificateResponse issue(@Valid @RequestBody IssueCertificateRequest request) {
        return enrollmentService.issue(request);
    }

    @GetMapping("/ui/enroll/requests/{id}")
    public RequestStateResponse state(@PathVariable String id) {
        return enrollmentService.requestState(id);
    }

    @GetMapping("/ui/enroll/requests")
    public List<RequestStateResponse> requests() {
        return enrollmentService.requests();
    }

    @GetMapping("/ui/clm/summary")
    public ClmSummaryResponse summary() {
        return enrollmentService.summary();
    }

    @PostMapping("/ui/enroll/requests/{id}/approve")
    public ApprovalResponse approve(@PathVariable String id) {
        return enrollmentService.approve(id);
    }

    @PostMapping("/ui/clm/revoke")
    public OperationResponse revoke(@Valid @RequestBody StateChangeRequest request) {
        return enrollmentService.revoke(request);
    }

    @PostMapping("/ui/clm/suspend")
    public OperationResponse suspend(@Valid @RequestBody StateChangeRequest request) {
        return enrollmentService.suspend(request);
    }

    @PostMapping("/ui/clm/activate")
    public OperationResponse activate(@Valid @RequestBody StateChangeRequest request) {
        return enrollmentService.activate(request);
    }

    @PostMapping("/ui/clm/renew")
    public OperationResponse renew(@Valid @RequestBody RenewRequest request) {
        return enrollmentService.renew(request);
    }

    @PostMapping("/ui/clm/rekey")
    public OperationResponse rekey(@Valid @RequestBody RekeyRequest request) {
        return enrollmentService.rekey(request);
    }

    @GetMapping("/ui/clm/inventory")
    public List<CertificateInventoryResponse> inventory() {
        return enrollmentService.inventory();
    }

    @GetMapping("/ui/clm/certificates/{serial}")
    public CertificateDetailResponse certificate(@PathVariable String serial) {
        return enrollmentService.certificate(serial);
    }

    @GetMapping("/ui/clm/certificates/{serial}/history")
    public List<CertificateHistoryEventResponse> certificateHistory(@PathVariable String serial) {
        return enrollmentService.certificateHistory(serial);
    }

    @PostMapping("/ui/clm/crl/generate")
    public CrlGenerationResponse generateCrl() {
        return enrollmentService.generateAdhocCrl();
    }
}

record IssueCertificateRequest(
        @NotBlank String deviceId,
        @NotBlank String profileId,
        @NotBlank String csrPem,
        @NotEmpty Map<String, String> proof,
        @NotBlank String requester,
        String kmsKeyId,
        Boolean approvalRequired
) {
}

record IssueCertificateResponse(String requestId, String state, List<String> nextActions) {
}

record RequestStateResponse(
        String requestId,
        String state,
        String deviceId,
        String profileId,
        String requester,
        String certificateSerial,
        Instant createdAt
) {
}

record ApprovalResponse(String requestId, String certificateSerial, String state, String note) {
}

record StateChangeRequest(
        @NotBlank String certificateSerial,
        @NotBlank String reason,
        @NotBlank String requestedBy,
        String comment
) {
}

record RenewRequest(@NotBlank String certificateSerial, @NotBlank String requestedBy) {
}

record RekeyRequest(
        @NotBlank String certificateSerial,
        @NotBlank String requestedBy,
        String newCsrPem,
        Map<String, String> proof,
        String kmsKeyId
) {
}

record OperationResponse(String operationId, String status, String workflowId, PropagationResponse propagation, String note) {
}

record PropagationResponse(String ocsp, String crl) {
}

record CrlGenerationResponse(String mode, String status, String note) {
}

record CertificateInventoryResponse(
        String certificateSerial,
        String deviceId,
        String requestId,
        String status,
        String previousStatus,
        Instant issuedAt,
        Instant expiresAt
) {
}

record ClmSummaryResponse(
        long totalRequests,
        long pendingRequests,
        long issuedRequests,
        long totalCertificates,
        long activeCertificates,
        long revokedCertificates,
        long nonActiveCertificates
) {
}

record CertificateDetailResponse(
        String certificateSerial,
        String deviceId,
        String requestId,
        String status,
        String previousStatus,
        Instant issuedAt,
        Instant expiresAt,
        String lastOperation,
        Instant lastOperationAt
) {
}

record CertificateHistoryEventResponse(
        Instant timestamp,
        String actor,
        String action,
        String details
) {
}
