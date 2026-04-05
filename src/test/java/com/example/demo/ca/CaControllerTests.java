package com.example.demo.ca;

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
class CaControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void subCaCreationEnforcesRootToIssuingHierarchy() throws Exception {
        mockMvc.perform(post("/ui/ca/subca/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "ISSUING",
                                  "name": "OEM-A Issuing CA",
                                  "region": "ap-south-1",
                                  "hsmKeyLabel": "issuing_hsm_key",
                                  "parentCaId": "ca_root_offline",
                                  "subjectDN": {
                                    "C": "IN",
                                    "O": "OEM-A",
                                    "CN": "OEM-A Issuing CA"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.csrPem").value(org.hamcrest.Matchers.containsString("BEGIN CERTIFICATE REQUEST")));
    }

    @Test
    void profileValidationReportsMissingRfc5280Extensions() throws Exception {
        mockMvc.perform(post("/ui/profiles/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Broken Profile",
                                  "usage": "CLIENT",
                                  "keyAlgorithm": "ECDSA_P256",
                                  "validityDays": 365,
                                  "eku": ["1.3.6.1.5.5.7.3.2"],
                                  "extensions": {
                                    "keyUsage": ["digitalSignature"]
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.violations").isArray());
    }

    @Test
    void publishedProfileCanBeFetchedById() throws Exception {
        String response = mockMvc.perform(post("/ui/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "OTA-Server-P256",
                                  "usage": "SERVER",
                                  "keyAlgorithm": "ECDSA_P256",
                                  "validityDays": 365,
                                  "eku": ["1.3.6.1.5.5.7.3.1"],
                                  "extensions": {
                                    "basicConstraints": "CA:false",
                                    "keyUsage": ["digitalSignature", "keyEncipherment"],
                                    "crlDp": "https://pki.oem-a.example/crl/server.crl",
                                    "ocsp": "https://pki.oem-a.example/ocsp"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String profileId = response.replaceAll(".*\"profileId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/ui/profiles/" + profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(profileId))
                .andExpect(jsonPath("$.validationRules").isArray());
    }
}
