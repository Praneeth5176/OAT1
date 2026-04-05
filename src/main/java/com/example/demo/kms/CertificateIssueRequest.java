package com.example.demo.kms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.Map;

public record CertificateIssueRequest(
        @NotBlank String keyId,
        @NotBlank String subjectDn,
        @NotBlank String issuerDn,
        @NotBlank String requester,
        @NotBlank String ownerApp,
        @NotEmpty List<String> subjectAltNames,
        Map<String, String> metadata
) {
}
