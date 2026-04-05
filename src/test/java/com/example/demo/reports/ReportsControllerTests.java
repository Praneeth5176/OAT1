package com.example.demo.reports;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReportsControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void runReportSupportsFiltersAndCsvExport() throws Exception {
        mockMvc.perform(post("/ui/enroll/issue")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deviceId": "report-device-001",
                                  "profileId": "p_ota_client",
                                  "csrPem": "-----BEGIN CERTIFICATE REQUEST-----\\nchallenge-report\\n-----END CERTIFICATE REQUEST-----",
                                  "proof": {
                                    "challenge": "challenge-report",
                                    "signature": "signed-challenge-report"
                                  },
                                  "requester": "report.user",
                                  "approvalRequired": false
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/ui/reports/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reportType": "certificate-issuance",
                                  "exportFormat": "csv",
                                  "filters": {
                                    "profile": "p_ota_client",
                                    "tenant": "t_oem_a"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportType").value("certificate-issuance"))
                .andExpect(jsonPath("$.exportFormat").value("CSV"))
                .andExpect(jsonPath("$.downloadPath").isNotEmpty());
    }

    @Test
    void scheduleReportAndDownloadGeneratedArtifact() throws Exception {
        String runResponse = mockMvc.perform(post("/ui/reports/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reportType": "admin-activity",
                                  "exportFormat": "pdf",
                                  "filters": {
                                    "tenant": "t_oem_a"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String reportId = runResponse.replaceAll(".*\"reportId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/ui/reports/schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reportType": "key-operations",
                                  "exportFormat": "csv",
                                  "scheduleName": "nightly-key-ops",
                                  "cadence": "DAILY",
                                  "filters": {
                                    "tenant": "t_oem_a"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduleName").value("nightly-key-ops"));

        mockMvc.perform(get("/ui/reports/" + reportId + "/download"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"));
    }
}
