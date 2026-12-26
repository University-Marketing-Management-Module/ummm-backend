package com.ummm.dev1.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev1.identity.api.ApplicantAccountApi;
import com.ummm.dev1.identity.entity.UserAccount;
import com.ummm.dev1.identity.repository.ApplicantAccountRepository;
import com.ummm.dev1.identity.repository.UserAccountRepository;
import com.ummm.dev1.identity.service.ApplicantAccountApiImpl;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev3.communication.api.NotificationApi;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Applicant account creation with the stub off: account, hashed temporary password, credentials email, reuse rules. Needs PostgreSQL. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "ummm.applicant-account.stub-enabled=false")
class ApplicantAccountIntegrationTest {
    private static final String TEMPLATE = "applicant-credentials-email.txt";

    @Autowired ApplicantAccountApi api;
    @Autowired UserAccountRepository users;
    @Autowired ApplicantAccountRepository links;
    @Autowired PasswordEncoder encoder;
    @Autowired MockMvc mvc;
    @MockBean EnquiryApi enquiries;
    @MockBean NotificationApi notifications;

    private String ref() { return "ENQ-A-" + UUID.randomUUID().toString().substring(0, 8); }

    private String email() { return "applicant-" + UUID.randomUUID().toString().substring(0, 8) + "@ummm.test"; }

    private void enquiry(String ref, String email) {
        when(enquiries.contact(ref)).thenReturn(new EnquiryApi.ContactDto(email, "0771234567", null, null, null, true, false, false));
        when(enquiries.get(ref)).thenReturn(new EnquiryApi.EnquiryDto(ref, "NEW", "I_KNOW", null, null, "Ms", "Asha", null, "Perera", null, null));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Map<String, Object> sentParams(String email) {
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass((Class) Map.class);
        verify(notifications).send(eq(email), eq("EMAIL"), eq(TEMPLATE), params.capture());
        return params.getValue();
    }

    @Test void createsAnApplicantAccountAndEmailsTheCredentials() {
        String ref = ref();
        String email = email();
        enquiry(ref, email);
        Long id = api.createFromApplication(ref);

        UserAccount user = users.findById(id).orElseThrow();
        assertEquals("APPLICANT", user.getUserType());
        assertTrue(user.isEnabled());
        assertTrue(user.getRoles().isEmpty());
        assertEquals(email, user.getEmail());
        assertTrue(links.findByRefNo(ref).isPresent());

        Map<String, Object> params = sentParams(email);
        String password = (String) params.get("temporaryPassword");
        assertTrue(encoder.matches(password, user.getPasswordHash()));
        assertNotEquals(password, user.getPasswordHash());
        assertEquals("Asha Perera", params.get("name"));
        assertEquals(email, params.get("email"));
        assertNotNull(params.get("loginUrl"));
    }

    @Test void theApplicantCanLogInWithTheTemporaryPassword() throws Exception {
        String ref = ref();
        String email = email();
        enquiry(ref, email);
        api.createFromApplication(ref);
        String password = (String) sentParams(email).get("temporaryPassword");
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userType").value("APPLICANT"));
    }

    @Test void callingAgainForTheSameReferenceReturnsTheSameAccountAndSendsOnce() {
        String ref = ref();
        enquiry(ref, email());
        Long first = api.createFromApplication(ref);
        Long second = api.createFromApplication(ref);
        assertEquals(first, second);
        verify(notifications, times(1)).send(any(), any(), any(), any());
    }

    @Test void aSecondApplicationFromTheSameEmailReusesTheAccount() {
        String email = email();
        String first = ref();
        String second = ref();
        enquiry(first, email);
        enquiry(second, email);
        Long accountId = api.createFromApplication(first);
        assertEquals(accountId, api.createFromApplication(second));
        assertTrue(links.findByRefNo(second).isPresent());
        verify(notifications, times(1)).send(any(), any(), any(), any());
    }

    @Test void aFailedEmailKeepsTheAccount() {
        String ref = ref();
        String email = email();
        enquiry(ref, email);
        when(notifications.send(any(), any(), any(), any())).thenThrow(new RuntimeException("smtp down"));
        Long id = api.createFromApplication(ref);
        assertNotNull(id);
        assertTrue(users.findByEmailIgnoreCase(email).isPresent());
    }

    @Test void aStaffEmailIsNeverTurnedIntoAnApplicant() {
        String ref = ref();
        enquiry(ref, "admin@ummm.test");
        assertNull(api.createFromApplication(ref));
        assertEquals("STAFF", users.findByEmailIgnoreCase("admin@ummm.test").orElseThrow().getUserType());
        assertFalse(links.findByRefNo(ref).isPresent());
        verifyNoInteractions(notifications);
    }

    @Test void withoutAnEmailNothingIsCreated() {
        String missing = ref();
        when(enquiries.contact(missing)).thenReturn(null);
        assertNull(api.createFromApplication(missing));

        String failing = ref();
        when(enquiries.contact(failing)).thenThrow(new RuntimeException("lookup failed"));
        assertNull(api.createFromApplication(failing));
        verifyNoInteractions(notifications);
    }

    @Test void temporaryPasswordsAreRandomAndPassThePasswordRule() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            String password = ApplicantAccountApiImpl.temporaryPassword();
            assertEquals(12, password.length());
            assertTrue(password.matches(".*[A-Za-z].*") && password.matches(".*\\d.*"));
            assertFalse(password.matches(".*[0O1lI].*"));
            seen.add(password);
        }
        assertEquals(300, seen.size());
    }
}