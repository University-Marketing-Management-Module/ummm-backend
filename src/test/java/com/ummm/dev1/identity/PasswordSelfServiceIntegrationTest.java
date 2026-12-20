package com.ummm.dev1.identity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev1.identity.entity.UserAccount;
import com.ummm.dev1.identity.repository.UserAccountRepository;
import com.ummm.shared.security.JwtService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Change, forgot and reset password end to end (FR-ACC-04). Needs PostgreSQL running. Each test rolls back. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordSelfServiceIntegrationTest {
    private static final String OLD = "OldPass123";
    private static final String NEW = "BrandNew456";

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired UserAccountRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping;

    private UserAccount account() {
        UserAccount user = new UserAccount();
        user.setEmail("self-" + UUID.randomUUID().toString().substring(0, 8) + "@ummm.test");
        user.setPasswordHash(encoder.encode(OLD));
        user.setFullName("Self Service");
        user.setUserType("STAFF");
        user.setEnabled(true);
        return users.save(user);
    }

    private String login(UserAccount user) {
        return "Bearer " + jwt.createAccessToken(user.getId(), user.getEmail(), "STAFF", List.of(), List.of());
    }

    private String otp(String email, String purpose) { return jwt.createOtpToken("EMAIL", email, purpose, 30); }

    private String changeBody(String oldPassword, String newPassword, String otpToken) {
        return "{\"oldPassword\":\"" + oldPassword + "\",\"newPassword\":\"" + newPassword + "\",\"otpToken\":\"" + otpToken + "\"}";
    }

    private String resetBody(String email, String newPassword, String otpToken) {
        return "{\"email\":\"" + email + "\",\"newPassword\":\"" + newPassword + "\",\"otpToken\":\"" + otpToken + "\"}";
    }

    private void loginStatus(String email, String password, int expected) throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().is(expected));
    }

    @Test void changePasswordWorksAndTheOldPasswordStops() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/me/change-password").header("Authorization", login(user)).contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(OLD, NEW, otp(user.getEmail(), TokenPurposes.CHANGE_PASSWORD))))
                .andExpect(status().isNoContent());
        loginStatus(user.getEmail(), NEW, 200);
        loginStatus(user.getEmail(), OLD, 401);
    }

    @Test void changePasswordNeedsALogin() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/me/change-password").contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(OLD, NEW, otp(user.getEmail(), TokenPurposes.CHANGE_PASSWORD))))
                .andExpect(status().isUnauthorized());
    }

    @Test void wrongCurrentPasswordIsRejected() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/me/change-password").header("Authorization", login(user)).contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody("WrongPass1", NEW, otp(user.getEmail(), TokenPurposes.CHANGE_PASSWORD))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password is incorrect"));
    }

    @Test void otpForSomeoneElsesEmailIsRejected() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/me/change-password").header("Authorization", login(user)).contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(OLD, NEW, otp("someone.else@ummm.test", TokenPurposes.CHANGE_PASSWORD))))
                .andExpect(status().isBadRequest());
        loginStatus(user.getEmail(), OLD, 200);
    }

    @Test void otpWithTheWrongPurposeIsRejected() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/me/change-password").header("Authorization", login(user)).contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(OLD, NEW, otp(user.getEmail(), TokenPurposes.PASSWORD_RESET))))
                .andExpect(status().isBadRequest());
    }

    @Test void weakOrUnchangedPasswordsAreRejected() throws Exception {
        UserAccount user = account();
        String token = otp(user.getEmail(), TokenPurposes.CHANGE_PASSWORD);
        mvc.perform(post("/api/v1/me/change-password").header("Authorization", login(user)).contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(OLD, "short", token)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/me/change-password").header("Authorization", login(user)).contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(OLD, OLD, token)))
                .andExpect(status().isBadRequest());
    }

    @Test void forgotPasswordGivesTheSameAnswerForKnownAndUnknownEmails() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + user.getEmail() + "\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@ummm.test\"}"))
                .andExpect(status().isNoContent());
    }

    @Test void resetPasswordWorksWithAVerifiedEmail() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody(user.getEmail(), NEW, otp(user.getEmail(), TokenPurposes.PASSWORD_RESET))))
                .andExpect(status().isNoContent());
        loginStatus(user.getEmail(), NEW, 200);
        loginStatus(user.getEmail(), OLD, 401);
    }

    @Test void resetPasswordRejectsAnUnknownEmailAWrongPurposeAndAWeakPassword() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody("nobody@ummm.test", NEW, otp("nobody@ummm.test", TokenPurposes.PASSWORD_RESET))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or expired verification"));
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody(user.getEmail(), NEW, otp(user.getEmail(), TokenPurposes.CHANGE_PASSWORD))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or expired verification"));
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody(user.getEmail(), "short", otp(user.getEmail(), TokenPurposes.PASSWORD_RESET))))
                .andExpect(status().isBadRequest());
        loginStatus(user.getEmail(), OLD, 200);
    }

    @Test void passwordChangesAreWrittenToTheAuditLog() throws Exception {
        UserAccount user = account();
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody(user.getEmail(), NEW, otp(user.getEmail(), TokenPurposes.PASSWORD_RESET))))
                .andExpect(status().isNoContent());
        String auditor = "Bearer " + jwt.createAccessToken(1L, "auditor@ummm.test", "STAFF", List.of(), List.of("AUDIT_VIEW"));
        mvc.perform(get("/api/v1/audit-logs?action=PASSWORD_RESET&refNo=" + user.getId()).header("Authorization", auditor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    /** FR-ACC-04: no account or auth endpoint may change a registered email or phone number. */
    @Test void noAccountEndpointChangesAnEmailOrPhone() {
        handlerMapping.getHandlerMethods().keySet().forEach(info -> info.getPatternValues().forEach(path -> {
            String lower = path.toLowerCase();
            if (lower.startsWith("/api/v1/me") || lower.startsWith("/api/v1/auth")) {
                assertFalse(lower.contains("email") || lower.contains("phone"), "Forbidden email/phone endpoint: " + path);
            }
        }));
    }

    @Test void staffUpdateIgnoresAnEmailInTheBody() throws Exception {
        UserAccount user = account();
        String manager = "Bearer " + jwt.createAccessToken(999L, "manager@ummm.test", "STAFF", List.of(), List.of("STAFF_MANAGE"));
        mvc.perform(put("/api/v1/admin/staff/" + user.getId()).header("Authorization", manager).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Renamed\",\"enabled\":true,\"roles\":[\"COUNSELLOR\"],\"email\":\"hacked@ummm.test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.getEmail()));
    }
}