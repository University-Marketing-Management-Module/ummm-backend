package com.ummm.dev5.audit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ummm.dev5.audit.controller.AuditController;
import com.ummm.dev5.audit.dto.AuditLogDto;
import com.ummm.dev5.audit.service.AuditService;
import com.ummm.shared.config.SecurityConfig;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.JwtService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Controller tests for GET /api/v1/audit-logs. FR-ENQ-10. */
@WebMvcTest(AuditController.class)   // loads only the web layer, no database
@Import(SecurityConfig.class)        // the team's security setup
class AuditControllerTest {

    @Autowired MockMvc mvc;            // sends fake HTTP requests
    @Autowired JwtService jwt;         // from SecurityConfig: creates a real token for the test
    @MockBean AuditService service;    // fake service, so we only test the controller

    /** A token for a signed-in staff member who has the AUDIT_VIEW permission. */
    private String bearer() {
        return "Bearer " + jwt.createAccessToken(1L, "tester@ummm.test", "STAFF",
                List.of("ADMIN"), List.of("AUDIT_VIEW"));
    }

    // Test 1: filters are accepted and the JSON comes back correctly
    @Test
    void ENQ10_search_returns_rows() throws Exception {
        AuditLogDto dto = new AuditLogDto(1L, "staff1", "ASSIGNED", "ENQUIRY", "ENQ-1042", "ok", Instant.now());
        when(service.search(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(dto), 0, 20, 1));

        mvc.perform(get("/api/v1/audit-logs?actor=staff1&refNo=ENQ-1042")
                        .header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].refNo").value("ENQ-1042"));
    }

    // Test 2: ISO date range parameters are parsed without error
    @Test
    void ENQ10_search_accepts_iso_date_range() throws Exception {
        when(service.search(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0));

        mvc.perform(get("/api/v1/audit-logs?from=2026-11-01T00:00:00Z&to=2026-11-30T23:59:59Z")
                        .header("Authorization", bearer()))
                .andExpect(status().isOk());
    }

    // Test 3: without a token the endpoint refuses the request (JWT security from Dev1)
    @Test
    void search_without_token_is_rejected() throws Exception {
        mvc.perform(get("/api/v1/audit-logs"))
                .andExpect(status().isUnauthorized());
    }
}