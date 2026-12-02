package com.ummm.dev5.routing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.routing.controller.CourseGroupController;
import com.ummm.dev5.routing.dto.CourseGroupRequest;
import com.ummm.dev5.routing.dto.CourseGroupResponse;
import com.ummm.dev5.routing.service.CourseGroupService;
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

/** Controller tests for /api/v1/course-groups. */
@WebMvcTest(CourseGroupController.class)
@Import(SecurityConfig.class)
@WithMockUser
class CourseGroupControllerTest {

    @Autowired MockMvc mvc;
    @MockBean CourseGroupService service;

    @Test
    void list_returns_200() throws Exception {
        when(service.list()).thenReturn(List.of());
        mvc.perform(get("/api/v1/course-groups")).andExpect(status().isOk());
    }

    @Test
    void create_returns_201() throws Exception {
        when(service.create(any(CourseGroupRequest.class)))
                .thenReturn(new CourseGroupResponse(1L, "Computing", true, List.of()));

        mvc.perform(post("/api/v1/course-groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Computing\",\"courses\":[{\"courseId\":\"C1\",\"courseCode\":\"CS101\",\"courseName\":\"Intro\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Computing"));
    }

    @Test
    void create_blank_name_is_400() throws Exception {
        mvc.perform(post("/api/v1/course-groups").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void create_course_without_id_is_400() throws Exception {
        mvc.perform(post("/api/v1/course-groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"courses\":[{\"courseCode\":\"CS101\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void delete_returns_204() throws Exception {
        mvc.perform(delete("/api/v1/course-groups/1")).andExpect(status().isNoContent());
    }
}
