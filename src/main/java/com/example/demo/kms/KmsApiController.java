package com.example.demo.kms;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/kms/v1")
public class KmsApiController {

    private final KmsService kmsService;

    public KmsApiController(KmsService kmsService) {
        this.kmsService = kmsService;
    }

    @PostMapping("/keys/generate")
    public KeyGenerationResponse generateKey(@Valid @RequestBody KeyGenerationRequest request) {
        return kmsService.generateKey(request);
    }

    @PostMapping("/crypto/sign")
    public CryptoOperationResponse sign(@Valid @RequestBody CryptoOperationRequest request) {
        return kmsService.crypto(request.withOperation("SIGN"));
    }

    @PostMapping("/crypto/decrypt")
    public CryptoOperationResponse decrypt(@Valid @RequestBody CryptoOperationRequest request) {
        return kmsService.crypto(request.withOperation("DECRYPT"));
    }

    @PostMapping("/certificates/issue")
    public CertificateIssueResponse issueCertificate(@Valid @RequestBody CertificateIssueRequest request) {
        return kmsService.issueCertificate(request);
    }
}
