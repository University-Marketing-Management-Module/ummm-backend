package com.ummm.dev4.application.service;

import com.ummm.dev4.application.api.ApplicationApi.ApplicationDto;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationApiImplTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private AuditApi auditApi;

    @InjectMocks
    private ApplicationApiImpl api;

    @Test
    void byRefNoReturnsApplication() {
        when(applicationRepository.findByRefNo("ENQ-1"))
                .thenReturn(Optional.of(new Application("ENQ-1")));

        ApplicationDto dto = api.byRefNo("ENQ-1");

        assertEquals("ENQ-1", dto.refNo());
        assertEquals("DRAFT", dto.status());
        assertEquals("NOT_STARTED", dto.documentStatus());
    }

    @Test
    void getThrowsNotFoundForUnknownId() {
        when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> api.get(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void updateStatusSavesAndAudits() {
        Application application = new Application("ENQ-1");
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

        api.updateStatus(1L, "REJECTED");

        assertEquals("REJECTED", application.getStatus());
        verify(applicationRepository).save(application);
        verify(auditApi).log("SYSTEM", "APPLICATION_STATUS_CHANGED", "APPLICATION",
                "ENQ-1", "Status changed to REJECTED");
    }

    @Test
    void updateStatusRejectsBlankStatus() {
        assertThrows(IllegalArgumentException.class, () -> api.updateStatus(1L, " "));
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void reviewQueueMapsPage() {
        when(applicationRepository.findAll(any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(new Application("ENQ-1")),
                        PageRequest.of(0, 10), 1));

        PageResponse<ApplicationDto> result = api.reviewQueue(0, 10);

        assertEquals(1, result.totalElements());
        assertEquals("ENQ-1", result.content().get(0).refNo());
    }
}