package com.ummm.dev2.enquiry.controller;

import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.service.EnquiryService;
import com.ummm.shared.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller tests for public POST /api/v1/enquiries (FR-ENQ-01, FR-ENQ-03, FR-ENQ-05).
 */
@WebMvcTest(EnquiryController.class)
@Import(SecurityConfig.class)
class EnquiryControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private EnquiryService enquiryService;

    @Test
    void ENQ01_ENQ05_createEnquiryIsPublicAndReturns201() throws Exception {
        when(enquiryService.createPublicEnquiry(any())).thenReturn(new EnquiryCreateResponse(
                "ENQ-1044", "NEW", false,
                "Enquiry data is automatically deleted after 12 months of inactivity."
        ));

        mvc.perform(post("/api/v1/enquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Mr",
                                  "firstName": "Kasun",
                                  "lastName": "Perera",
                                  "ageGroup": "18_OR_OVER",
                                  "source": "WEB",
                                  "phone": "+94771234567",
                                  "email": "kasun@example.com",
                                  "programmeId": "CS-BSC",
                                  "programme": "BSc (Hons) Computer Science",
                                  "preferredContactMethod": "EMAIL",
                                  "entryPath": "KNOW_PROCESS",
                                  "contactConsent": true,
                                  "marketingConsent": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.refNo").value("ENQ-1044"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.pendingProgrammeMatch").value(false))
                .andExpect(jsonPath("$.deletionNotice").isNotEmpty());
    }

    @Test
    void ENQ03_createEnquiryWithoutConsentReturns400ValidationError() throws Exception {
        mvc.perform(post("/api/v1/enquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Mr",
                                  "firstName": "Kasun",
                                  "lastName": "Perera",
                                  "ageGroup": "18_OR_OVER",
                                  "source": "WEB",
                                  "phone": "+94771234567",
                                  "email": "kasun@example.com",
                                  "preferredContactMethod": "EMAIL",
                                  "entryPath": "KNOW_PROCESS",
                                  "contactConsent": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.contactConsent").exists());
    }
}
