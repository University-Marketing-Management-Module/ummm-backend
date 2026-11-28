package com.ummm.dev5.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ummm.dev5.audit.dto.AuditLogDto;
import com.ummm.dev5.audit.entity.AuditLog;
import com.ummm.dev5.audit.repository.AuditLogRepository;
import com.ummm.dev5.audit.service.AuditApiImpl;
import com.ummm.dev5.audit.service.AuditService;
import com.ummm.shared.response.PageResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

/** Unit tests for the audit log service and API. SRS 1.3 / FR-ENQ-10. */
class AuditServiceTest {

    // A fake repository, so no real database is needed
    private final AuditLogRepository repo = mock(AuditLogRepository.class);
    private final AuditService service = new AuditService(repo);

    // Test 1: log() saves every field and sets a timestamp
    @Test
    void ENQ10_log_saves_all_fields_and_timestamp() {
        service.log("staff1", "ENQUIRY_REJECTED", "ENQUIRY", "ENQ-1042", "reason: duplicate");

        ArgumentCaptor<AuditLog> cap = ArgumentCaptor.forClass(AuditLog.class);
        verify(repo).save(cap.capture()); // capture what was saved
        AuditLog saved = cap.getValue();
        assertEquals("staff1", saved.getActor());
        assertEquals("ENQUIRY_REJECTED", saved.getAction());
        assertEquals("ENQUIRY", saved.getEntityType());
        assertEquals("ENQ-1042", saved.getRefNo());
        assertEquals("reason: duplicate", saved.getDetails());
        assertNotNull(saved.getCreatedAt());
    }

    // Test 2: AuditApi just forwards to the service
    @Test
    void ENQ10_auditApi_delegates_to_service() {
        AuditService mockService = mock(AuditService.class);
        new AuditApiImpl(mockService).log("a", "B", "C", "D", "E");
        verify(mockService).log("a", "B", "C", "D", "E");
    }

    // Test 3: search converts rows to DTOs and fixes bad paging values
    @Test
    void ENQ10_search_maps_rows_and_clamps_page_size() {
        AuditLog row = new AuditLog();
        row.setActor("staff1");
        row.setAction("ASSIGNED");
        row.setRefNo("ENQ-1");
        Page<AuditLog> page = new PageImpl<>(List.of(row));
        when(repo.findAll(ArgumentMatchers.<Specification<AuditLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        // page -5 should become 0, size 5000 should become 100
        PageResponse<AuditLogDto> res = service.search("staff", null, null, null, null, -5, 5000);

        assertEquals(1, res.content().size());
        assertEquals("staff1", res.content().get(0).actor());
        assertEquals(0, res.page());
        assertEquals(100, res.size());
        assertEquals(1, res.totalElements());
    }
}