package com.ummm.dev5.routing;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.routing.controller.RejectionController;
import com.ummm.dev5.routing.service.RejectionService;
import com.ummm.shared.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RejectionController.class)
@Import(SecurityConfig.class)
@WithMockUser
class RejectionControllerTest {

    @Autowired MockMvc mvc;
    @MockBean RejectionService service;

    @Test
    void RTE09_valid_request_is_201() throws Exception {
        mvc.perform(post("/api/v1/rejections").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entityType\":\"ENQUIRY\",\"refNo\":\"ENQ-1\",\"reason\":\"Not eligible\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void RTE09_missing_reason_is_400() throws Exception {
        mvc.perform(post("/api/v1/rejections").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entityType\":\"ENQUIRY\",\"refNo\":\"ENQ-1\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}