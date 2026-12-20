package com.ummm.dev1.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev1.identity.repository.UserAccountRepository;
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

/** Staff account endpoints end to end (FR-RTE-15). Needs PostgreSQL running. Each test rolls back. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StaffAdminIntegrationTest {
    private static final String URL = "/api/v1/admin/staff";
    private static final String PASSWORD = "Sturdy123";

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired UserAccountRepository users;
    @Autowired ObjectMapper json;

    private String bearer(long accountId, String... permissions) {
        return "Bearer " + jwt.createAccessToken(accountId, "tester@ummm.test", "STAFF", List.of("TEST"), List.of(permissions));
    }

    private String manager() { return bearer(999L, "STAFF_MANAGE"); }

    private String newEmail() { return "staff-" + UUID.randomUUID().toString().substring(0, 8) + "@ummm.test"; }

    private long create(String email, String password, String rolesJson) throws Exception {
        String body = mvc.perform(post(URL).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"fullName\":\"Test Staff\",\"password\":\"" + password
                                + "\",\"roles\":" + rolesJson + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private void login(String email, String password, int expectedStatus) throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    @Test void createdStaffAppearsInTheListWithoutAPassword() throws Exception {
        String email = newEmail();
        create(email, PASSWORD, "[\"COUNSELLOR\"]");
        mvc.perform(get(URL + "?size=100").header("Authorization", manager()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.email=='" + email + "')]").exists())
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
    }

    @Test void createdStaffCanLogInWithTheirPassword() throws Exception {
        String email = newEmail();
        create(email, PASSWORD, "[\"COUNSELLOR\"]");
        login(email, PASSWORD, 200);
        login(email, "WrongPass1", 401);
    }

    @Test void duplicateEmailIsAConflict() throws Exception {
        String email = newEmail();
        create(email, PASSWORD, "[\"COUNSELLOR\"]");
        mvc.perform(post(URL).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"fullName\":\"Again\",\"password\":\"" + PASSWORD
                                + "\",\"roles\":[\"COUNSELLOR\"]}"))
                .andExpect(status().isConflict());
    }

    @Test void weakPasswordIsRejected() throws Exception {
        mvc.perform(post(URL).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + newEmail() + "\",\"fullName\":\"Weak\",\"password\":\"short\",\"roles\":[\"COUNSELLOR\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test void unknownRoleIsRejected() throws Exception {
        mvc.perform(post(URL).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + newEmail() + "\",\"fullName\":\"Nobody\",\"password\":\"" + PASSWORD
                                + "\",\"roles\":[\"NO_SUCH_ROLE\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test void invalidEmailReturnsAValidationError() throws Exception {
        mvc.perform(post(URL).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"fullName\":\"Bad\",\"password\":\"" + PASSWORD + "\",\"roles\":[\"COUNSELLOR\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.email").exists());
    }

    @Test void updateChangesTheNameAndRoles() throws Exception {
        long id = create(newEmail(), PASSWORD, "[\"COUNSELLOR\"]");
        mvc.perform(put(URL + "/" + id).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Renamed\",\"enabled\":true,\"roles\":[\"MARKETING_HEAD\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Renamed"))
                .andExpect(jsonPath("$.roles[0]").value("MARKETING_HEAD"))
                .andExpect(jsonPath("$.roles.length()").value(1));
    }

    @Test void disabledStaffCannotLogIn() throws Exception {
        String email = newEmail();
        long id = create(email, PASSWORD, "[\"COUNSELLOR\"]");
        mvc.perform(put(URL + "/" + id).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test Staff\",\"enabled\":false,\"roles\":[\"COUNSELLOR\"]}"))
                .andExpect(status().isOk());
        login(email, PASSWORD, 401);
    }

    @Test void youCannotDisableYourOwnAccount() throws Exception {
        long adminId = users.findByEmailIgnoreCase("admin@ummm.test").orElseThrow().getId();
        create(newEmail(), PASSWORD, "[\"ADMIN\"]");
        mvc.perform(put(URL + "/" + adminId).header("Authorization", bearer(adminId, "STAFF_MANAGE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Admin\",\"enabled\":false,\"roles\":[\"ADMIN\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You cannot disable your own account"));
    }

    @Test void theLastAdministratorIsProtected() throws Exception {
        var admin = users.findByEmailIgnoreCase("admin@ummm.test").orElseThrow();
        users.findAll().stream()
                .filter(u -> !u.getId().equals(admin.getId()) && u.getRoles().stream().anyMatch(r -> "ADMIN".equals(r.getCode())))
                .forEach(u -> u.setEnabled(false));
        users.flush();
        mvc.perform(put(URL + "/" + admin.getId()).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Admin\",\"enabled\":false,\"roles\":[\"ADMIN\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("At least one enabled administrator must remain"));
        mvc.perform(put(URL + "/" + admin.getId()).header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Admin\",\"enabled\":true,\"roles\":[\"COUNSELLOR\"]}"))
                .andExpect(status().isConflict());
    }

    @Test void unknownStaffIdIsNotFound() throws Exception {
        mvc.perform(put(URL + "/999999").header("Authorization", manager()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ghost\",\"enabled\":true,\"roles\":[\"COUNSELLOR\"]}"))
                .andExpect(status().isNotFound());
    }

    @Test void withoutStaffManageTheEndpointIsForbidden() throws Exception {
        mvc.perform(get(URL).header("Authorization", bearer(1L, "AUDIT_VIEW"))).andExpect(status().isForbidden());
    }

    @Test void staffCreationIsWrittenToTheAuditLog() throws Exception {
        long id = create(newEmail(), PASSWORD, "[\"COUNSELLOR\"]");
        mvc.perform(get("/api/v1/audit-logs?action=STAFF_CREATED&refNo=" + id).header("Authorization", bearer(1L, "AUDIT_VIEW")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}