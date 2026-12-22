package com.ummm.dev1.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev1.identity.repository.RoleRepository;
import com.ummm.shared.security.JwtService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Role management endpoints end to end (FR-RTE-15). Needs PostgreSQL running. Each test rolls back. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RoleAdminIntegrationTest {
    private static final String URL = "/api/v1/admin/roles";

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired RoleRepository roles;
    @Autowired ObjectMapper json;

    private String bearer(String... permissions) {
        return "Bearer " + jwt.createAccessToken(1L, "tester@ummm.test", "STAFF", List.of("TEST"), List.of(permissions));
    }

    private String newCode() {
        return "TEST_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private long createRole(String code, String permissionsJson) throws Exception {
        String body = mvc.perform(post(URL).header("Authorization", bearer("ROLE_MANAGE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"name\":\"Test role\",\"permissions\":" + permissionsJson + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test void createdRoleAppearsInTheList() throws Exception {
        String code = newCode();
        createRole(code, "[\"ENQUIRY_VIEW\"]");
        mvc.perform(get(URL).header("Authorization", bearer("ROLE_MANAGE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='" + code + "')]").exists());
    }

    @Test void duplicateCodeIsAConflict() throws Exception {
        String code = newCode();
        createRole(code, "[]");
        mvc.perform(post(URL).header("Authorization", bearer("ROLE_MANAGE")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"name\":\"Again\",\"permissions\":[]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test void unknownPermissionIsABadRequest() throws Exception {
        mvc.perform(post(URL).header("Authorization", bearer("ROLE_MANAGE")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + newCode() + "\",\"name\":\"Bad\",\"permissions\":[\"NOT_A_PERMISSION\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test void invalidCodeReturnsAValidationError() throws Exception {
        mvc.perform(post(URL).header("Authorization", bearer("ROLE_MANAGE")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"lower case\",\"name\":\"Bad\",\"permissions\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.code").exists());
    }

    @Test void updateReplacesThePermissions() throws Exception {
        long id = createRole(newCode(), "[\"ENQUIRY_VIEW\"]");
        mvc.perform(put(URL + "/" + id).header("Authorization", bearer("ROLE_MANAGE")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\",\"permissions\":[\"REPORT_VIEW\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.permissions[0]").value("REPORT_VIEW"))
                .andExpect(jsonPath("$.permissions.length()").value(1));
    }

    @Test void roleCanBeDisabledAndEnabled() throws Exception {
        long id = createRole(newCode(), "[]");
        mvc.perform(patch(URL + "/" + id + "/enabled").header("Authorization", bearer("ROLE_MANAGE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(patch(URL + "/" + id + "/enabled").header("Authorization", bearer("ROLE_MANAGE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}"))
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test void adminRoleCannotBeDisabled() throws Exception {
        long adminId = roles.findByCode("ADMIN").orElseThrow().getId();
        mvc.perform(patch(URL + "/" + adminId + "/enabled").header("Authorization", bearer("ROLE_MANAGE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isConflict());
    }

    @Test void withoutRoleManageTheEndpointIsForbidden() throws Exception {
        mvc.perform(get(URL).header("Authorization", bearer("AUDIT_VIEW")))
                .andExpect(status().isForbidden());
    }
    @Test void roleChangesAreWrittenToTheAuditLog() throws Exception {
        String code = newCode();
        createRole(code, "[]");
        mvc.perform(get("/api/v1/audit-logs?action=ROLE_CREATED&refNo=" + code).header("Authorization", bearer("AUDIT_VIEW")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}