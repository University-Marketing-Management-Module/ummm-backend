package com.ummm.dev4.application.service;

import com.ummm.dev4.application.dto.ApplicationStartRequest;
import com.ummm.dev4.application.dto.ApplicationStartResponse;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Handles application creation for DEV04.
@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final AuditApi auditApi;

    // Injects the repository and audit API.
    public ApplicationService(
            ApplicationRepository applicationRepository,
            AuditApi auditApi) {
        this.applicationRepository = applicationRepository;
        this.auditApi = auditApi;
    }

    // Starts an application for an existing enquiry.
    @Transactional
    public ApplicationStartResponse startApplication(ApplicationStartRequest request) {

        String refNo = request.refNo();

        // TODO: validate request.linkToken() / request.otpToken() through the
        // DEV01 token API once it exists. Until then the token is NOT verified.

        // Prevents duplicate applications for the same enquiry.
        if (applicationRepository.findByRefNo(refNo).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An application already exists for this enquiry."
            );
        }

        // Creates and saves a new draft application.
        Application saved = applicationRepository.save(new Application(refNo));

        // Records the successful application creation.
        auditApi.log(
                "SYSTEM",
                "APPLICATION_CREATED",
                "APPLICATION",
                refNo,
                "Application draft created"
        );

        // Returns the saved application details.
        return new ApplicationStartResponse(
                saved.getId(),
                saved.getRefNo(),
                saved.getStatus(),
                saved.getDocumentStatus()
        );
    }
}