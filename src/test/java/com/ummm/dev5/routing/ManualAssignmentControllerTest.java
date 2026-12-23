package com.ummm.dev5.routing;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.routing.controller.AssignmentController;
import com.ummm.dev5.routing.dto.AssignmentResponse;
import com.ummm.dev5.routing.enums.AssignmentType;
import com.ummm.dev5.routing.service.AssignmentService;
import com.ummm.shared.config.SecurityConfig;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** Controller tests for PUT /api/v1/assignments/{refNo}. RTE-03. */
@WebMvcTest(AssignmentController.class)
@Import(SecurityConfig.class)
@WithMockUser
class ManualAssignmentControllerTest {

    @Autowired MockMvc mvc;
    @MockBean AssignmentService service;

    @Test
    void RTE03_put_returns_200_with_new_assignment() throws Exception {
        when(service.reassign("ENQ-1042", 102L, "Counsellor on leave")).thenReturn(
                new AssignmentResponse("ENQ-1042", 102L, 10L, AssignmentType.MANUAL, "head", Instant.now()));

        mvc.perform(put("/api/v1/assignments/ENQ-1042")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"counsellorId\":102,\"reason\":\"Counsellor on leave\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.counsellorId").value(102))
                .andExpect(jsonPath("$.assignmentType").value("MANUAL"));
    }

    @Test
    void RTE03_missing_reason_is_400_and_service_is_not_called() throws Exception {
        mvc.perform(put("/api/v1/assignments/ENQ-1042")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"counsellorId\":102}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void RTE03_service_rejection_becomes_400() throws Exception {
        when(service.reassign("ENQ-1042", 999L, "because"))
                .thenThrow(new IllegalArgumentException("Staff member 999 is not an active member of any counsellor group"));

        mvc.perform(put("/api/v1/assignments/ENQ-1042")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"counsellorId\":999,\"reason\":\"because\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithAnonymousUser
    void RTE03_put_without_login_is_401() throws Exception {
        mvc.perform(put("/api/v1/assignments/ENQ-1042")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"counsellorId\":102,\"reason\":\"because\"}"))
                .andExpect(status().isUnauthorized());
    }
}