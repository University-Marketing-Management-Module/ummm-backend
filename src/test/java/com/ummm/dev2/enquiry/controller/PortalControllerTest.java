package com.ummm.dev2.enquiry.controller;

import com.ummm.dev2.enquiry.dto.StartApplicationResponse;
import com.ummm.dev2.enquiry.service.EnquiryStatusService;
import com.ummm.shared.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Controller tests for public POST /api/v1/enquiries/{refNo}/start-application (FR-PORT-04, FR-RTE-08). */
@WebMvcTest(PortalController.class)
@Import(SecurityConfig.class)
class PortalControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private EnquiryStatusService statusService;

    @Test
    void PORT04_startApplicationIsPublicWithOtpHeader() throws Exception {
        when(statusService.startApplication("ENQ-1044", "otp-start"))
                .thenReturn(new StartApplicationResponse("ENQ-1044", "/apply?refNo=ENQ-1044"));

        mvc.perform(post("/api/v1/enquiries/ENQ-1044/start-application")
                        .header("X-Otp-Token", "otp-start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refNo").value("ENQ-1044"))
                .andExpect(jsonPath("$.applicationUrl").value("/apply?refNo=ENQ-1044"));
    }
}
