package com.example.demo.kms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KmsApiControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void kmsApiRequiresSecurityHeaders() throws Exception {
        mockMvc.perform(post("/kms/v1/crypto/sign")
                        .contentType("application/json")
                        .content("""
                                {
                                  "keyId": "key_seed_001",
                                  "payload": "firmware-digest"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void kmsApiSignsViaHsmWhenHeadersArePresent() throws Exception {
        mockMvc.perform(post("/kms/v1/crypto/sign")
                        .header("X-Client-Cert-Subject", "CN=ota-release")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-value")
                        .header("X-OAuth-Scopes", "kms:crypto profile")
                        .contentType("application/json")
                        .content("""
                                {
                                  "keyId": "key_seed_001",
                                  "payload": "firmware-digest",
                                  "requester": "release.bot",
                                  "clientApp": "ota-release"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operation").value("SIGN"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.result").isNotEmpty());
    }

    @Test
    void kmsApiDecryptEndpointIsAvailable() throws Exception {
        mockMvc.perform(post("/kms/v1/crypto/decrypt")
                        .header("X-Client-Cert-Subject", "CN=telematics-core")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-value")
                        .header("X-OAuth-Scopes", "kms:crypto")
                        .contentType("application/json")
                        .content("""
                                {
                                  "keyId": "key_seed_002",
                                  "payload": "ciphertext"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operation").value("DECRYPT"));
    }

    @Test
    void certificateIssueEndpointIsAvailable() throws Exception {
        mockMvc.perform(post("/kms/v1/certificates/issue")
                        .header("X-Client-Cert-Subject", "CN=ca-issuer")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-value")
                        .header("X-OAuth-Scopes", "kms:crypto")
                        .contentType("application/json")
                        .content("""
                                {
                                  "keyId": "key_seed_001",
                                  "subjectDn": "CN=device-001,O=OEM-A",
                                  "issuerDn": "CN=OTA Signing CA,O=OEM-A",
                                  "requester": "ca.service",
                                  "ownerApp": "ca",
                                  "subjectAltNames": ["DNS:device-001.oem-a.example"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ISSUED"))
                .andExpect(jsonPath("$.certificatePem").exists());
    }
}
