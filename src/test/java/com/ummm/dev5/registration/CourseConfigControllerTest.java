package com.ummm.dev5.registration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.registration.controller.CourseConfigController;
import com.ummm.dev5.registration.service.CourseConfigService;
import com.ummm.dev5.registration.service.IitApiFailedListener;
import com.ummm.shared.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CourseConfigController.class)
@Import(SecurityConfig.class)
@WithMockUser
class CourseConfigControllerTest {

    @Autowired MockMvc mvc;
    @MockBean CourseConfigService service;
    @MockBean IitApiFailedListener iit;

    @Test
    void list_is_200() throws Exception {
        mvc.perform(get("/api/v1/course-config")).andExpect(status().isOk());
    }

    @Test
    void save_is_200() throws Exception {
        mvc.perform(put("/api/v1/course-config/C1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"overrides\":{\"open\":true}}")).andExpect(status().isOk());
    }

    @Test
    void empty_overrides_is_400() throws Exception {
        mvc.perform(put("/api/v1/course-config/C1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"overrides\":{}}")).andExpect(status().isBadRequest());
    }
}