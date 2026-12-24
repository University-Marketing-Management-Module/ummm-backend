package com.ummm.dev1.identity;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev1.identity.api.DraftApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.shared.security.JwtService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Draft endpoints with link tokens, OTP tokens and staff access (FR-APP-06). Needs PostgreSQL running. Each test rolls back. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DraftEndpointsIntegrationTest {
    private static final String DRAFT = "{\"firstName\":\"Asha\",\"step\":2}";

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired DraftApi drafts;
    @MockBean EnquiryApi enquiries;

    private String ref() { return "ENQ-D-" + UUID.randomUUID().toString().substring(0, 8); }

    private String linkToken(String ref) { return jwt.createLinkToken(ref, TokenPurposes.APPLICATION_LINK, 7); }

    private String otpToken(String channel, String target, String purpose) { return jwt.createOtpToken(channel, target, purpose, 30); }

    private void enquiryHasContact(String ref, String email, String phone) {
        when(enquiries.contact(ref)).thenReturn(new EnquiryApi.ContactDto(email, phone, null, null, null, true, false, false));
    }

    @Test void guestWithALinkTokenCanSaveAndReadADraft() throws Exception {
        String ref = ref();
        mvc.perform(put("/api/v1/drafts/" + ref).header("X-Link-Token", linkToken(ref))
                        .contentType(MediaType.APPLICATION_JSON).content(DRAFT))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/drafts/" + ref).header("X-Link-Token", linkToken(ref)))
                .andExpect(status().isOk())
                .andExpect(content().string(DRAFT));
    }

    @Test void aLinkTokenForAnotherReferenceIsRejected() throws Exception {
        mvc.perform(put("/api/v1/drafts/" + ref()).header("X-Link-Token", linkToken(ref()))
                        .contentType(MediaType.APPLICATION_JSON).content(DRAFT))
                .andExpect(status().isUnauthorized());
    }

    @Test void noTokenIsRejected() throws Exception {
        String ref = ref();
        mvc.perform(get("/api/v1/drafts/" + ref)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(put("/api/v1/drafts/" + ref).contentType(MediaType.APPLICATION_JSON).content(DRAFT))
                .andExpect(status().isUnauthorized());
    }

    @Test void anOtpTokenForTheEnquiryEmailWorks() throws Exception {
        String ref = ref();
        enquiryHasContact(ref, "asha@ummm.test", "0771234567");
        mvc.perform(put("/api/v1/drafts/" + ref)
                        .header("X-Otp-Token", otpToken("EMAIL", "ASHA@ummm.test", TokenPurposes.START_APPLICATION))
                        .contentType(MediaType.APPLICATION_JSON).content(DRAFT))
                .andExpect(status().isNoContent());
    }

    @Test void aPhoneOtpTokenMatchesAcrossNumberFormats() throws Exception {
        String ref = ref();
        enquiryHasContact(ref, "asha@ummm.test", "0771234567");
        mvc.perform(put("/api/v1/drafts/" + ref)
                        .header("X-Otp-Token", otpToken("SMS", "+94771234567", TokenPurposes.START_APPLICATION))
                        .contentType(MediaType.APPLICATION_JSON).content(DRAFT))
                .andExpect(status().isNoContent());
    }

    @Test void anOtpTokenForAnotherEmailIsRejected() throws Exception {
        String ref = ref();
        enquiryHasContact(ref, "asha@ummm.test", "0771234567");
        mvc.perform(put("/api/v1/drafts/" + ref)
                        .header("X-Otp-Token", otpToken("EMAIL", "someone.else@ummm.test", TokenPurposes.START_APPLICATION))
                        .contentType(MediaType.APPLICATION_JSON).content(DRAFT))
                .andExpect(status().isUnauthorized());
    }

    @Test void anOtpTokenWithTheWrongPurposeIsRejected() throws Exception {
        String ref = ref();
        enquiryHasContact(ref, "asha@ummm.test", "0771234567");
        mvc.perform(put("/api/v1/drafts/" + ref)
                        .header("X-Otp-Token", otpToken("EMAIL", "asha@ummm.test", TokenPurposes.ENQUIRY_SUBMIT))
                        .contentType(MediaType.APPLICATION_JSON).content(DRAFT))
                .andExpect(status().isUnauthorized());
    }

    @Test void aFailingContactLookupIsTreatedAsDenied() throws Exception {
        String ref = ref();
        when(enquiries.contact(ref)).thenThrow(new RuntimeException("lookup failed"));
        mvc.perform(get("/api/v1/drafts/" + ref)
                        .header("X-Otp-Token", otpToken("EMAIL", "asha@ummm.test", TokenPurposes.START_APPLICATION)))
                .andExpect(status().isUnauthorized());
    }

    @Test void staffWithApplicationReviewCanReadButNotWrite() throws Exception {
        String ref = ref();
        drafts.save(ref, DRAFT);
        String staff = "Bearer " + jwt.createAccessToken(1L, "staff@ummm.test", "STAFF", List.of("TEST"), List.of("APPLICATION_REVIEW"));
        mvc.perform(get("/api/v1/drafts/" + ref).header("Authorization", staff))
                .andExpect(status().isOk()).andExpect(content().string(DRAFT));
        mvc.perform(put("/api/v1/drafts/" + ref).header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"step\":3}"))
                .andExpect(status().isUnauthorized());
    }

    @Test void invalidJsonIsABadRequest() throws Exception {
        String ref = ref();
        mvc.perform(put("/api/v1/drafts/" + ref).header("X-Link-Token", linkToken(ref))
                        .contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test void aSubmittedDraftCannotBeChanged() throws Exception {
        String ref = ref();
        drafts.save(ref, DRAFT);
        drafts.markSubmitted(ref);
        mvc.perform(put("/api/v1/drafts/" + ref).header("X-Link-Token", linkToken(ref))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"step\":3}"))
                .andExpect(status().isConflict());
    }
}