package com.ummm.dev5.routing;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.routing.controller.AssignmentController;
import com.ummm.dev5.routing.dto.AssignmentHistoryResponse;
import com.ummm.dev5.routing.enums.AssignmentType;
import com.ummm.dev5.routing.service.AssignmentService;
import com.ummm.shared.config.SecurityConfig;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** Controller tests for /api/v1/assignments. RTE-14. */
@WebMvcTest(AssignmentController.class)
@Import(SecurityConfig.class)
@WithMockUser
class AssignmentControllerTest {

    @Autowired MockMvc mvc;
    @MockBean AssignmentService service;

    @Test
    void RTE14_history_returns_200_with_rows() throws Exception {
        when(service.history("ENQ-1042")).thenReturn(List.of(
                new AssignmentHistoryResponse(1L, "ENQ-1042", null, 102L, AssignmentType.AUTOMATIC,
                        "system", null, Instant.now())));

        mvc.perform(get("/api/v1/assignments/ENQ-1042/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].newCounsellorId").value(102))
                .andExpect(jsonPath("$[0].changeType").value("AUTOMATIC"));
    }

    @Test
    @WithAnonymousUser
    void history_without_login_is_401() throws Exception {
        mvc.perform(get("/api/v1/assignments/ENQ-1042/history"))
                .andExpect(status().isUnauthorized());
    }
}