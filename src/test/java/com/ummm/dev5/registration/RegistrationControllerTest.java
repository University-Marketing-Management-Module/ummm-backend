package com.ummm.dev5.registration;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.registration.controller.RegistrationController;
import com.ummm.dev5.registration.service.RegistrationService;
import com.ummm.shared.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RegistrationController.class)
@Import(SecurityConfig.class)
@WithMockUser
class RegistrationControllerTest {

    @Autowired MockMvc mvc;
    @MockBean RegistrationService service;

    @Test
    void list_is_200() throws Exception {
        mvc.perform(get("/api/v1/registration")).andExpect(status().isOk());
    }

    @Test
    void student_is_200() throws Exception {
        mvc.perform(get("/api/v1/students/5")).andExpect(status().isOk());
    }

    @Test
    void update_is_200() throws Exception {
        mvc.perform(patch("/api/v1/registration/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"physicalDocsVerified\":true}"))
                .andExpect(status().isOk());
    }

    @Test
    void too_long_iit_id_is_400() throws Exception {
        mvc.perform(patch("/api/v1/registration/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"iitId\":\"" + "x".repeat(51) + "\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}