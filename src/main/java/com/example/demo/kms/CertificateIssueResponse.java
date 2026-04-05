package com.example.demo.kms;

import java.time.Instant;

public record CertificateIssueResponse(
        String certificateId,
        String status,
        String keyId,
        String serialNumber,
        Instant issuedAt,
        Instant validUntil,
        String certificatePem,
        String note
) {
}
