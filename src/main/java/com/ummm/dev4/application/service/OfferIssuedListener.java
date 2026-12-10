package com.ummm.dev4.application.service;

import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.events.Events;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Locks the application details when DEV03 issues an offer (FR-APP-12).
@Service
public class OfferIssuedListener {

    private final ApplicationRepository applicationRepository;
    private final AuditApi auditApi;

    public OfferIssuedListener(ApplicationRepository applicationRepository,
                               AuditApi auditApi) {
        this.applicationRepository = applicationRepository;
        this.auditApi = auditApi;
    }

    @EventListener
    @Transactional
    public void onOfferIssued(Events.OfferIssued event) {
        applicationRepository.findById(event.applicationId()).ifPresent(application -> {
            application.lockDetails();
            applicationRepository.save(application);
            auditApi.log("SYSTEM", "APPLICATION_DETAILS_LOCKED", "APPLICATION",
                    application.getRefNo(), "Offer issued: details locked");
        });
    }
}