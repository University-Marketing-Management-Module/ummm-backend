package com.ummm.dev5.routing;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.routing.controller.WorkloadController;
import com.ummm.dev5.routing.dto.AssignedEnquiry;
import com.ummm.dev5.routing.dto.WorkloadResponse;
import com.ummm.dev5.routing.enums.AssignmentType;
import com.ummm.dev5.routing.enums.GroupMemberRole;
import com.ummm.dev5.routing.service.WorkloadService;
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

/** Controller tests for GET /api/v1/workload. RTE-11, RTE-12. */
@WebMvcTest(WorkloadController.class)
@Import(SecurityConfig.class)
@WithMockUser
class WorkloadControllerTest {

    @Autowired MockMvc mvc;
    @MockBean WorkloadService service;

    private WorkloadResponse sample() {
        return new WorkloadResponse(101L, "Counsellor A", GroupMemberRole.COUNSELLOR, List.of(10L), 1, 1,
                List.of(new AssignedEnquiry("ENQ-1", AssignmentType.AUTOMATIC, "system", Instant.now())));
    }

    @Test
    void RTE11_returns_200_with_counts_and_enquiries() throws Exception {
        when(service.workload(null, null)).thenReturn(List.of(sample()));

        mvc.perform(get("/api/v1/workload"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].staffId").value(101))
                .andExpect(jsonPath("$[0].assignedCount").value(1))
                .andExpect(jsonPath("$[0].enquiries[0].refNo").value("ENQ-1"));
    }

    @Test
    void RTE11_filters_are_passed_to_the_service() throws Exception {
        when(service.workload(10L, 101L)).thenReturn(List.of(sample()));

        mvc.perform(get("/api/v1/workload").param("groupId", "10").param("staffId", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].staffId").value(101));
    }

    @Test
    @WithAnonymousUser
    void workload_without_login_is_401() throws Exception {
        mvc.perform(get("/api/v1/workload")).andExpect(status().isUnauthorized());
    }
}