package com.example.demo.admin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminAuthControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void weakPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/ui/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "kms.admin@example.com",
                                  "displayName": "KMS Admin",
                                  "roles": ["KMS_ADMIN"],
                                  "mfaRequired": true,
                                  "tenantId": "t_oem_a",
                                  "password": "weakpass"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginRequiresMfaForPrivilegedUser() throws Exception {
        mockMvc.perform(post("/ui/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pki.admin@example.com",
                                  "password": "AdminPortal#2026",
                                  "tenant": "t_oem_a"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaRequired").value(true))
                .andExpect(jsonPath("$.challengeId").isNotEmpty());
    }

    @Test
    void accountLocksAfterFiveFailedAttempts() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/ui/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "username": "pki.admin@example.com",
                                      "password": "WrongPassword#2026",
                                      "tenant": "t_oem_a"
                                    }
                                    """))
                    .andExpect(status().isBadRequest());
        }

        mockMvc.perform(post("/ui/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pki.admin@example.com",
                                  "password": "AdminPortal#2026",
                                  "tenant": "t_oem_a"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void disableUserEndpointUpdatesStatus() throws Exception {
        String response = mockMvc.perform(post("/ui/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "auditor@example.com",
                                  "displayName": "Tenant Auditor",
                                  "roles": ["AUDITOR"],
                                  "mfaRequired": false,
                                  "tenantId": "t_oem_a",
                                  "password": "AuditorUser#2026"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String userId = response.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(put("/ui/admin/users/" + userId + "/disable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "role cleanup"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));
    }

    @Test
    void selfRegistrationCreatesUserWhoCanLogInWithTenantName() throws Exception {
        mockMvc.perform(post("/ui/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "new.user@example.com",
                                  "displayName": "New Portal User",
                                  "tenant": "OEM-A",
                                  "password": "NewPortalUser#2026"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new.user@example.com"))
                .andExpect(jsonPath("$.tenantId").value("t_oem_a"));

        mockMvc.perform(post("/ui/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "new.user@example.com",
                                  "password": "NewPortalUser#2026",
                                  "tenant": "OEM-A"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaRequired").value(false))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
