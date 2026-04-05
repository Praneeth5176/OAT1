package com.example.demo.clm;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EnrollmentControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void issueSupportsCsrProofAndKmsValidation() throws Exception {
        mockMvc.perform(post("/ui/enroll/issue")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deviceId": "device-001",
                                  "profileId": "p_ota_client",
                                  "csrPem": "-----BEGIN CERTIFICATE REQUEST-----\\nchallenge-123\\n-----END CERTIFICATE REQUEST-----",
                                  "proof": {
                                    "challenge": "challenge-123",
                                    "signature": "signed-challenge-123"
                                  },
                                  "requester": "device.owner",
                                  "kmsKeyId": "key_seed_001",
                                  "approvalRequired": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("ACTIVE"));
    }

    @Test
    void suspendAndActivateEndpointsPreserveStateMachine() throws Exception {
        String response = mockMvc.perform(post("/ui/enroll/issue")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deviceId": "device-002",
                                  "profileId": "p_ota_client",
                                  "csrPem": "-----BEGIN CERTIFICATE REQUEST-----\\nchallenge-456\\n-----END CERTIFICATE REQUEST-----",
                                  "proof": {
                                    "challenge": "challenge-456",
                                    "signature": "signed-challenge-456"
                                  },
                                  "requester": "device.owner",
                                  "approvalRequired": false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String requestId = response.replaceAll(".*\"requestId\":\"([^\"]+)\".*", "$1");

        String serial = mockMvc.perform(get("/ui/enroll/requests/" + requestId))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()
                .replaceAll(".*\"certificateSerial\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/ui/clm/suspend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "certificateSerial": "%s",
                                  "reason": "investigation",
                                  "requestedBy": "sec.ops"
                                }
                                """.formatted(serial)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.propagation.ocsp").value("UPDATED_IMMEDIATELY"));

        mockMvc.perform(post("/ui/clm/activate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "certificateSerial": "%s",
                                  "reason": "cleared",
                                  "requestedBy": "sec.ops"
                                }
                                """.formatted(serial)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void adhocCrlGenerationEndpointExists() throws Exception {
        mockMvc.perform(post("/ui/clm/crl/generate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("ADHOC"))
                .andExpect(jsonPath("$.status").value("ADHOC_COMPLETE"));
    }
}
