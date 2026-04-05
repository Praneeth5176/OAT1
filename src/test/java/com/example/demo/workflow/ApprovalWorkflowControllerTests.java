package com.example.demo.workflow;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApprovalWorkflowControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void bulkWorkflowRequiresDualControlWithDistinctRoles() throws Exception {
        String workflow = mockMvc.perform(post("/ui/approval-workflows/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "operationId": "bulk_rotate_001",
                                  "operationType": "BULK_KEY_ROTATION"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("BULK_OPERATION"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String workflowId = workflow.replaceAll(".*\"workflowId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/ui/approvals/" + workflowId + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "approver": "alice",
                                  "role": "PKI_ADMIN",
                                  "comment": "approved"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(post("/ui/approvals/" + workflowId + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "approver": "bob",
                                  "role": "PKI_ADMIN",
                                  "comment": "duplicate role"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/ui/approvals/" + workflowId + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "approver": "carol",
                                  "role": "SECURITY_OFFICER",
                                  "comment": "approved"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.approvalsReceived").value(2));
    }

    @Test
    void approvalAliasRejectEndpointUpdatesWorkflowState() throws Exception {
        String workflow = mockMvc.perform(post("/ui/approval-workflows/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "operationId": "bulk_revoke_001",
                                  "operationType": "BULK_REVOCATION"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String workflowId = workflow.replaceAll(".*\"workflowId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/ui/approvals/" + workflowId + "/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "approver": "sec.officer",
                                  "role": "SECURITY_OFFICER",
                                  "reason": "policy mismatch",
                                  "comment": "rejected"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectedBy").value("sec.officer"))
                .andExpect(jsonPath("$.rejectionReason").value("policy mismatch"));
    }
}
