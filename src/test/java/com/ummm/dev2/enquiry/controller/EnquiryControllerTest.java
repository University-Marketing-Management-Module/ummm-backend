package com.ummm.dev2.enquiry.controller;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev2.enquiry.api.EnquiryApi.ContactDto;
import com.ummm.dev2.enquiry.api.EnquiryApi.EnquiryDto;
import com.ummm.dev2.enquiry.dto.DuplicateCheckResponse;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.dto.EnquiryStatusResponse;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.service.DuplicateCheckService;
import com.ummm.dev2.enquiry.service.EnquiryService;
import com.ummm.dev2.enquiry.service.EnquiryStatusService;
import com.ummm.shared.config.SecurityConfig;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Controller tests for all /api/v1/enquiries endpoints (FR-ENQ-01 to FR-ENQ-09, FR-RTE-09). */
@WebMvcTest(EnquiryController.class)
@Import(SecurityConfig.class)
class EnquiryControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwt;

    @MockBean private EnquiryService enquiryService;
    @MockBean private DuplicateCheckService duplicateCheckService;
    @MockBean private EnquiryStatusService statusService;
    @MockBean private EnquiryApi enquiryApi;

    private String bearer(String... permissions) {
        return "Bearer " + jwt.createAccessToken(1L, "staff@ummm.test", "STAFF", List.of("STAFF"), List.of(permissions));
    }

    @Test
    void ENQ02_duplicateCheckIsPublic() throws Exception {
        when(duplicateCheckService.check(any(), any()))
                .thenReturn(new DuplicateCheckResponse(false, true, false, null, null));

        mvc.perform(post("/api/v1/enquiries/duplicate-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\",\"phone\":\"+94771234567\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sharedContactDetected").value(true))
                .andExpect(jsonPath("$.otpRequired").value(false));
    }

    @Test
    void ENQ01_ENQ04_ENQ05_createEnquiryIsPublicAndReturns201() throws Exception {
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
                                  "marketingConsent": false,
                                  "emailOtpToken": "email-tok",
                                  "phoneOtpToken": "phone-tok"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.refNo").value("ENQ-1044"))
                .andExpect(jsonPath("$.status").value("NEW"));
    }

    @Test
    void ENQ03_ENQ04_missingConsentAndOtpTokensReturn400() throws Exception {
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
                .andExpect(jsonPath("$.fields.contactConsent").exists())
                .andExpect(jsonPath("$.fields.emailOtpToken").exists())
                .andExpect(jsonPath("$.fields.phoneOtpToken").exists());
    }

    @Test
    void ENQ09_statusEndpointIsPublic() throws Exception {
        when(statusService.trackStatus(any())).thenReturn(new EnquiryStatusResponse(
                "ENQ-1044", "ASSIGNED", "NEED_COUNSELLOR", "CS", Instant.now(), Instant.now()));

        mvc.perform(post("/api/v1/enquiries/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refNo\":\"ENQ-1044\",\"otpToken\":\"tok-status\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refNo").value("ENQ-1044"))
                .andExpect(jsonPath("$.status").value("ASSIGNED"));
    }

    @Test
    void RTE09_staffEnquiryRequiresAuthAndReturns201() throws Exception {
        mvc.perform(post("/api/v1/enquiries/staff")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        when(enquiryService.createStaffEnquiry(any(), anyString()))
                .thenReturn(new EnquiryCreateResponse("ENQ-1045", "NEW", false, "notice"));

        mvc.perform(post("/api/v1/enquiries/staff")
                        .header("Authorization", bearer("ENQUIRY_CREATE_STAFF"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Ms",
                                  "firstName": "Nimali",
                                  "lastName": "Silva",
                                  "ageGroup": "18_OR_OVER",
                                  "source": "WALK_IN",
                                  "phone": "+94772222222",
                                  "email": "nimali@example.com",
                                  "preferredContactMethod": "PHONE",
                                  "entryPath": "KNOW_PROCESS",
                                  "contactConsent": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.refNo").value("ENQ-1045"));
    }

    @Test
    void ENQ06_ENQ08_searchGetContactStatisticsStatusAndProgrammeEndpointsWork() throws Exception {
        EnquiryDto dto = new EnquiryDto("ENQ-1044", "NEW", "KNOW_PROCESS", "CS", "WEB",
                "Mr", "Kasun", null, "Perera", "18_OR_OVER", null);
        when(enquiryApi.search(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(List.of(dto), 0, 20, 1));
        when(enquiryApi.get("ENQ-1044")).thenReturn(dto);
        when(enquiryApi.contact("ENQ-1044")).thenReturn(
                new ContactDto("kasun@example.com", "+94771234567", "EMAIL", null, null, true, false, false));
        when(enquiryApi.statistics("source")).thenReturn(Map.of("WEB", 1L));

        Enquiry matched = new Enquiry("ENQ-1044", EntryPath.KNOW_PROCESS, SourceType.WEB,
                "Mr", "Kasun", "Perera", "18_OR_OVER", "kasun@example.com", "+94771234567", "EMAIL", true);
        matched.setProgramme("BSc (Hons) Computer Science");
        when(enquiryService.matchProgramme(eq("ENQ-1044"), any(), anyString())).thenReturn(matched);

        String token = bearer("ENQUIRY_VIEW");

        mvc.perform(get("/api/v1/enquiries").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(get("/api/v1/enquiries/statistics").param("groupBy", "source").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.WEB").value(1));

        mvc.perform(get("/api/v1/enquiries/ENQ-1044").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refNo").value("ENQ-1044"));

        mvc.perform(get("/api/v1/enquiries/ENQ-1044/contact").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("kasun@example.com"));

        mvc.perform(patch("/api/v1/enquiries/ENQ-1044/status")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isNoContent());
        verify(enquiryApi).updateStatus("ENQ-1044", "ASSIGNED");

        mvc.perform(patch("/api/v1/enquiries/ENQ-1044/programme")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"programmeId\":\"CS-BSC\",\"programmeName\":\"BSc (Hons) Computer Science\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.programme").value("BSc (Hons) Computer Science"));
    }
}
