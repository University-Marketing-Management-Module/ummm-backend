package com.ummm.dev4.application.service;

import com.ummm.dev4.application.dto.ApplicationStartRequest;
import com.ummm.dev4.application.dto.ApplicationStartResponse;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Tests application-start business logic without PostgreSQL.
@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private AuditApi auditApi;

    @InjectMocks
    private ApplicationService applicationService;

    @Test
    void shouldCreateDraftApplicationForNewEnquiry() {

        // NOTE: token validation is not implemented yet (waiting for DEV01).
        ApplicationStartRequest request =
                new ApplicationStartRequest("ENQ-TEST-001", null, "otp-test");

        when(applicationRepository.findByRefNo("ENQ-TEST-001"))
                .thenReturn(Optional.empty());
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApplicationStartResponse response = applicationService.startApplication(request);

        assertEquals("ENQ-TEST-001", response.refNo());
        assertEquals("DRAFT", response.status());
        assertEquals("NOT_STARTED", response.documentStatus());

        verify(applicationRepository).save(any(Application.class));
        verify(auditApi).log("SYSTEM", "APPLICATION_CREATED", "APPLICATION",
                "ENQ-TEST-001", "Application draft created");
    }

    @Test
    void shouldNotCreateDuplicateApplication() {

        ApplicationStartRequest request =
                new ApplicationStartRequest("ENQ-TEST-001", null, "otp-test");

        when(applicationRepository.findByRefNo("ENQ-TEST-001"))
                .thenReturn(Optional.of(new Application("ENQ-TEST-001")));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> applicationService.startApplication(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("An application already exists for this enquiry.",
                exception.getReason());

        verify(applicationRepository, never()).save(any());
        verify(auditApi, never()).log(any(), any(), any(), any(), any());
    }
}