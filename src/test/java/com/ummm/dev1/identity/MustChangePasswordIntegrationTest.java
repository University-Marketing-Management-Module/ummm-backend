package com.ummm.dev1.identity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev1.identity.api.ApplicantAccountApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.shared.security.JwtService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The mustChangePassword flag: set for new applicant and staff accounts, returned at login, cleared by change and reset. Needs PostgreSQL. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "ummm.applicant-account.stub-enabled=false")
class MustChangePasswordIntegrationTest {
    private static final String NEW_PASSWORD = "BrandNew456";

    @Autowired MockMvc mvc;
    @Autowired ApplicantAccountApi applicants;
    @Autowired JwtService jwt;
    @Autowired ObjectMapper json;
    @MockBean EnquiryApi enquiries;
    @MockBean NotificationApi notifications;

    private String email() { return "must-" + UUID.randomUUID().toString().substring(0, 8) + "@ummm.test"; }

    /** Creates an applicant account through the real service and returns the temporary password that was emailed. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private String createApplicant(String email) {
        String ref = "ENQ-M-" + UUID.randomUUID().toString().substring(0, 8);
        when(enquiries.contact(ref)).thenReturn(new EnquiryApi.ContactDto(email, "0771234567", null, null, null, true, false, false));
        when(enquiries.get(ref)).thenReturn(new EnquiryApi.EnquiryDto(ref, "NEW", "I_KNOW", null, null, "Ms", "Asha", null, "Perera", null, null));
        applicants.createFromApplication(ref);
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass((Class) Map.class);
        verify(notifications).send(eq(email), eq("EMAIL"), eq("applicant-credentials"), params.capture());
        return (String) params.getValue().get("temporaryPassword");
    }

    private String login(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private boolean mustChange(String loginBody) throws Exception {
        return json.readTree(loginBody).get("mustChangePassword").asBoolean();
    }

    @Test void aNewApplicantMustChangeTheTemporaryPassword() throws Exception {
        String email = email();
        String password = createApplicant(email);
        assertTrue(mustChange(login(email, password)));
    }

    @Test void changingThePasswordClearsTheFlag() throws Exception {
        String email = email();
        String password = createApplicant(email);
        String accessToken = json.readTree(login(email, password)).get("accessToken").asText();
        String otp = jwt.createOtpToken("EMAIL", email, TokenPurposes.CHANGE_PASSWORD, 30);
        mvc.perform(post("/api/v1/me/change-password").header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"" + password + "\",\"newPassword\":\"" + NEW_PASSWORD + "\",\"otpToken\":\"" + otp + "\"}"))
                .andExpect(status().isNoContent());
        assertFalse(mustChange(login(email, NEW_PASSWORD)));
    }

    @Test void resettingThePasswordClearsTheFlag() throws Exception {
        String email = email();
        String password = createApplicant(email);
        assertTrue(mustChange(login(email, password)));
        String otp = jwt.createOtpToken("EMAIL", email, TokenPurposes.PASSWORD_RESET, 30);
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"newPassword\":\"" + NEW_PASSWORD + "\",\"otpToken\":\"" + otp + "\"}"))
                .andExpect(status().isNoContent());
        assertFalse(mustChange(login(email, NEW_PASSWORD)));
    }

    @Test void theSeededAdminIsNotForcedToChangeThePassword() throws Exception {
        assertFalse(mustChange(login("admin@ummm.test", "ChangeMe@123")));
    }

    @Test void newStaffMustChangeTheInitialPassword() throws Exception {
        String email = email();
        String manager = "Bearer " + jwt.createAccessToken(999L, "manager@ummm.test", "STAFF", List.of("TEST"), List.of("STAFF_MANAGE"));
        mvc.perform(post("/api/v1/admin/staff").header("Authorization", manager).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"fullName\":\"Test Staff\",\"password\":\"Sturdy123\",\"roles\":[\"COUNSELLOR\"]}"))
                .andExpect(status().isCreated());
        assertTrue(mustChange(login(email, "Sturdy123")));
    }
}