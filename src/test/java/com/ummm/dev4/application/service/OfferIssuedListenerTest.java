package com.ummm.dev4.application.service;

import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.events.Events;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OfferIssuedListenerTest {

    @Mock private ApplicationRepository applicationRepository;
    @Mock private AuditApi auditApi;

    @InjectMocks
    private OfferIssuedListener listener;

    @Test
    void locksDetailsAndAudits() {
        Application application = new Application("ENQ-1");
        when(applicationRepository.findById(5L)).thenReturn(Optional.of(application));

        listener.onOfferIssued(new Events.OfferIssued(5L, "ENQ-1"));

        assertTrue(application.isDetailsLocked());
        verify(applicationRepository).save(application);
        verify(auditApi).log("SYSTEM", "APPLICATION_DETAILS_LOCKED", "APPLICATION",
                "ENQ-1", "Offer issued: details locked");
    }

    @Test
    void ignoresUnknownApplication() {
        when(applicationRepository.findById(9L)).thenReturn(Optional.empty());

        listener.onOfferIssued(new Events.OfferIssued(9L, "ENQ-9"));

        verify(applicationRepository, never()).save(any());
        verifyNoInteractions(auditApi);
    }
}