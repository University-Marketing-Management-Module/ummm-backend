package com.ummm.dev1.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.shared.security.JwtService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Login, common error format and @RequirePermission, end to end. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthAndPermissionIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;

    /** A signed token carrying only the given permissions. */
    private String bearer(String... permissions) {
        return "Bearer " + jwt.createAccessToken(1L, "tester@ummm.test", "STAFF", List.of("TEST"), List.of(permissions));
    }

    @Test void seededAdminCanLogIn() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@ummm.test\",\"password\":\"ChangeMe@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.userType").value("STAFF"));
    }

    @Test void wrongPasswordUsesTheCommonErrorShape() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@ummm.test\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.fields").exists());
    }

    @Test void invalidLoginBodyReturnsValidationError() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.email").exists());
    }

    @Test void permissionListNeedsAToken() throws Exception {
        mvc.perform(get("/api/v1/admin/permissions"))
                .andExpect(status().isUnauthorized());
    }

    @Test void permissionListIsForbiddenWithoutRoleManage() throws Exception {
        mvc.perform(get("/api/v1/admin/permissions").header("Authorization", bearer("AUDIT_VIEW")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test void permissionListWorksWithRoleManage() throws Exception {
        mvc.perform(get("/api/v1/admin/permissions").header("Authorization", bearer("ROLE_MANAGE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").isNotEmpty());
    }
}