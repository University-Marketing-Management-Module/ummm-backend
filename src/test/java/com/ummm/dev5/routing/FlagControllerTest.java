package com.ummm.dev5.routing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.routing.controller.FlagController;
import com.ummm.dev5.routing.dto.FlagResponse;
import com.ummm.dev5.routing.enums.FlagStatus;
import com.ummm.dev5.routing.service.FlagService;
import com.ummm.shared.config.SecurityConfig;
import com.ummm.shared.response.PageResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

/** Controller tests for GET /api/v1/flags and PATCH /api/v1/flags/{id}. ENQ-11. */
@WebMvcTest(FlagController.class)
@Import(SecurityConfig.class)
@WithMockUser
class FlagControllerTest {

    @Autowired MockMvc mvc;
    @MockBean FlagService service;

    private FlagResponse sample(FlagStatus status) {
        return new FlagResponse(5L, "ENQ-1", "ENQ-2", "same phone", status, null, null, Instant.now());
    }

    @Test
    void ENQ11_list_returns_200_with_flags() throws Exception {
        when(service.list(FlagStatus.OPEN, 0, 20))
                .thenReturn(new PageResponse<>(List.of(sample(FlagStatus.OPEN)), 0, 20, 1));

        mvc.perform(get("/api/v1/flags").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].refNo").value("ENQ-1"))
                .andExpect(jsonPath("$.content[0].status").value("OPEN"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void ENQ11_patch_returns_200_with_updated_flag() throws Exception {
        when(service.review(5L, FlagStatus.LINKED, "Same family")).thenReturn(sample(FlagStatus.LINKED));

        mvc.perform(patch("/api/v1/flags/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"LINKED\",\"note\":\"Same family\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LINKED"));
    }

    @Test
    void ENQ11_missing_decision_is_400_and_service_is_not_called() throws Exception {
        mvc.perform(patch("/api/v1/flags/5").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void ENQ11_unknown_decision_text_is_400() throws Exception {
        mvc.perform(patch("/api/v1/flags/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"MAYBE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ENQ11_decision_open_becomes_400() throws Exception {
        when(service.review(5L, FlagStatus.OPEN, null)).thenThrow(new IllegalArgumentException("decision must be KEPT_SEPARATE or LINKED"));

        mvc.perform(patch("/api/v1/flags/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"OPEN\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ENQ11_already_reviewed_is_409() throws Exception {
        when(service.review(any(), any(), any())).thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "already reviewed"));

        mvc.perform(patch("/api/v1/flags/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"LINKED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithAnonymousUser
    void ENQ11_without_login_is_401() throws Exception {
        mvc.perform(get("/api/v1/flags")).andExpect(status().isUnauthorized());
    }
}