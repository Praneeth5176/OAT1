package com.example.demo.ca;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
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
public class CaController {

    private final CaService caService;

    public CaController(CaService caService) {
        this.caService = caService;
    }

    @GetMapping("/ui/ca/list")
    public List<CaSummaryResponse> listAuthorities() {
        return caService.listAuthorities();
    }

    @GetMapping("/ui/ca/summary")
    public CaOverviewResponse summary() {
        return caService.summary();
    }

    @GetMapping("/ui/ca/{caId}")
    public CaSummaryResponse authority(@PathVariable String caId) {
        return caService.authority(caId);
    }

    @GetMapping("/ui/ca/{caId}/history")
    public List<CaHistoryEventResponse> authorityHistory(@PathVariable String caId) {
        return caService.history(caId);
    }

    @PostMapping("/ui/ca/root/create")
    public CreateCaResponse createRootCa(@Valid @RequestBody CreateRootCaRequest request) {
        return caService.createRootCa(request);
    }

    @PostMapping("/ui/ca/subca/create")
    public CreateCaResponse createSubCa(@Valid @RequestBody CreateSubCaRequest request) {
        return caService.createSubCa(request);
    }

    @PostMapping("/ui/ca/{caId}/publish-chain")
    public CaActionResponse publishChain(@PathVariable String caId) {
        return caService.publishChain(caId);
    }

    @PostMapping("/ui/ca/{caId}/rotate-key")
    public CaActionResponse rotateKey(@PathVariable String caId) {
        return caService.rotateKey(caId);
    }

    @GetMapping("/ui/profiles/{id}")
    public ProfileResponse profile(@PathVariable String id) {
        return caService.profile(id);
    }

    @GetMapping("/ui/profiles")
    public List<ProfileResponse> profiles() {
        return caService.listProfiles();
    }

    @PostMapping("/ui/profiles")
    public ProfileResponse saveProfile(@Valid @RequestBody ProfileRequest request) {
        return caService.createOrUpdateProfile(request);
    }

    @PostMapping("/ui/profiles/validate")
    public ProfileValidationResponse validateProfile(@Valid @RequestBody ProfileRequest request) {
        return caService.validateProfile(request);
    }

    @PostMapping("/ui/profiles/{id}/publish")
    public ProfileResponse publishProfile(@PathVariable String id) {
        return caService.publishProfile(id);
    }

    @PostMapping("/ui/profiles/{id}/unpublish")
    public ProfileResponse unpublishProfile(@PathVariable String id) {
        return caService.unpublishProfile(id);
    }
}

record CreateRootCaRequest(
        @NotBlank String name,
        @NotBlank String region,
        @NotBlank String hsmKeyLabel,
        @NotEmpty Map<String, String> subjectDN,
        @NotBlank String ceremonyOwner
) {
}

record CreateSubCaRequest(
        @NotBlank String type,
        @NotBlank String name,
        @NotBlank String region,
        @NotBlank String hsmKeyLabel,
        @NotBlank String parentCaId,
        @NotEmpty Map<String, String> subjectDN
) {
}

record CreateCaResponse(String caId, String status, String workflowId, String csrPem, String note) {
}

record CaSummaryResponse(
        String caId,
        String type,
        String name,
        String region,
        String status,
        String chainStatus,
        String hsmKeyLabel,
        String parentCaId,
        String hierarchyPath,
        String workflowId,
        String workflowStatus,
        int approvalsReceived,
        int approvalsRequired,
        String csrPem,
        Map<String, String> subjectDN,
        String lastAction,
        Instant lastActionAt,
        Instant createdAt
) {
}

record CaOverviewResponse(
        long totalAuthorities,
        long offlineRoots,
        long issuingAuthorities,
        long pendingApprovalAuthorities,
        long publishedChains,
        long unpublishedChains,
        long keyRotationPending
) {
}

record CaHistoryEventResponse(
        Instant timestamp,
        String actor,
        String action,
        String details
) {
}

record CaActionResponse(String caId, String status, String note) {
}

record ProfileRequest(
        String profileId,
        @NotBlank String name,
        @NotBlank String usage,
        @NotBlank String keyAlgorithm,
        @Min(1) int validityDays,
        @NotEmpty List<String> eku,
        @NotEmpty Map<String, Object> extensions
) {
}

record ProfileResponse(
        String profileId,
        String name,
        String usage,
        String keyAlgorithm,
        int validityDays,
        int version,
        Map<String, ?> extensions,
        String status,
        List<String> validationRules,
        Instant updatedAt
) {
}

record ProfileValidationResponse(
        boolean valid,
        List<String> validationRules,
        List<String> violations
) {
}
