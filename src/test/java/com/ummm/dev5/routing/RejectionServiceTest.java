package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.api.ApplicationApi;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.entity.Rejection;
import com.ummm.dev5.routing.enums.RejectionEntityType;
import com.ummm.dev5.routing.repository.RejectionRepository;
import com.ummm.dev5.routing.service.RejectionService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class RejectionServiceTest {

    // Fake versions of everything the service uses
    private final RejectionRepository repo = mock(RejectionRepository.class);
    private final EnquiryApi enquiries = mock(EnquiryApi.class);
    private final ApplicationApi applications = mock(ApplicationApi.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final RejectionService service = new RejectionService(repo, enquiries, applications, audit);

    @Test
    void RTE09_rejecting_an_enquiry_saves_audits_and_updates_status() {
        when(repo.save(any(Rejection.class))).thenAnswer(i -> i.getArgument(0));

        service.reject(RejectionEntityType.ENQUIRY, "ENQ-1", "Not eligible");

        verify(audit).log("system", "ENQUIRY_REJECTED", "ENQUIRY", "ENQ-1", "reason=Not eligible");
        verify(enquiries).updateStatus("ENQ-1", "REJECTED");
    }

    @Test
    void RTE09_blank_reason_is_refused() {
        assertThrows(IllegalArgumentException.class,
                () -> service.reject(RejectionEntityType.ENQUIRY, "ENQ-1", "  "));
        verifyNoInteractions(repo, audit, enquiries);
    }

    @Test
    void RTE10_second_rejection_is_refused() {
        when(repo.existsByRefNoAndEntityType("ENQ-1", RejectionEntityType.ENQUIRY)).thenReturn(true);

        assertThrows(ResponseStatusException.class,
                () -> service.reject(RejectionEntityType.ENQUIRY, "ENQ-1", "again"));
        verifyNoInteractions(audit, enquiries);
    }
}