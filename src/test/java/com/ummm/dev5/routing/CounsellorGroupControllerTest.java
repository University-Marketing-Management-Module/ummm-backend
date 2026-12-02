package com.ummm.dev5.routing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.routing.controller.CounsellorGroupController;
import com.ummm.dev5.routing.dto.GroupRequest;
import com.ummm.dev5.routing.dto.GroupResponse;
import com.ummm.dev5.routing.service.GroupService;
import com.ummm.shared.config.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** Controller tests for /api/v1/counsellor-groups. */
@WebMvcTest(CounsellorGroupController.class)
@Import(SecurityConfig.class)
@WithMockUser
class CounsellorGroupControllerTest {

    @Autowired MockMvc mvc;
    @MockBean GroupService service;

    @Test
    void list_returns_200() throws Exception {
        when(service.list()).thenReturn(List.of());
        mvc.perform(get("/api/v1/counsellor-groups")).andExpect(status().isOk());
    }

    @Test
    void create_returns_201() throws Exception {
        when(service.create(any(GroupRequest.class)))
                .thenReturn(new GroupResponse(1L, "Computing Counsellors", true, List.of(), List.of(), List.of()));

        mvc.perform(post("/api/v1/counsellor-groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Computing Counsellors\",\"courseGroupIds\":[1],\"members\":[{\"staffId\":101}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Computing Counsellors"));
    }

    @Test
    void create_blank_name_is_400() throws Exception {
        mvc.perform(post("/api/v1/counsellor-groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void addMember_missing_staffId_is_400() throws Exception {
        mvc.perform(post("/api/v1/counsellor-groups/1/members").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
