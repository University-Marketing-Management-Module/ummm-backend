package com.ummm.dev5.routing;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.ummm.dev5.routing.controller.ManagerEnquiryController;
import com.ummm.dev5.routing.service.ManagerEnquiryService;
import com.ummm.shared.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ManagerEnquiryController.class)
@Import(SecurityConfig.class)
@WithMockUser
class ManagerEnquiryControllerTest {

    @Autowired MockMvc mvc;
    @MockBean ManagerEnquiryService service;

    @Test
    void ENQ12_export_returns_a_csv_file() throws Exception {
        when(service.exportCsv(null, null, null, null)).thenReturn("refNo\r\n");

        mvc.perform(get("/api/v1/manager/enquiries/export.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"enquiries.csv\""));
    }

    @Test
    @WithAnonymousUser
    void ENQ12_without_login_is_401() throws Exception {
        mvc.perform(get("/api/v1/manager/enquiries")).andExpect(status().isUnauthorized());
    }
}