package com.ummm.dev5.registration.service;

import com.ummm.dev4.application.api.ApplicationApi;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.registration.api.RegistrationApi;
import com.ummm.dev5.registration.dto.*;
import com.ummm.dev5.registration.entity.Registration;
import com.ummm.dev5.registration.repository.RegistrationRepository;
import com.ummm.shared.events.Events;
import com.ummm.shared.response.PageResponse;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationService implements RegistrationApi {
    private final RegistrationRepository repo;
    private final ApplicationApi applications;
    private final AuditApi audit;
    private final ApplicationEventPublisher events;

    public RegistrationService(RegistrationRepository repo, ApplicationApi applications,
                               AuditApi audit, ApplicationEventPublisher events) {
        this.repo = repo;
        this.applications = applications;
        this.audit = audit;
        this.events = events;
    }

    /** Called by Dev4 when payment is PAID. Calling twice returns the same registration. */
    @Override
    @Transactional
    public Long start(Long applicationId) {
        Optional<Registration> existing = repo.findByApplicationId(applicationId);
        if (existing.isPresent()) {
            return existing.get().getId();
        }

        ApplicationApi.ApplicationDto app = applications.get(applicationId);
        if (app == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }

        String refNo = app.refNo();
        Registration saved = repo.save(new Registration(applicationId, refNo));
        audit.log("system", "REGISTRATION_STARTED", "APPLICATION", refNo, "");
        return saved.getId();
    }

    @Transactional(readOnly = true)
    public PageResponse<RegistrationResponse> list(int page, int size) {
        var result = repo.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageResponse<>(result.map(Registration::toResponse).getContent(),
                page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public RegistrationResponse get(Long applicationId) {
        return find(applicationId).toResponse();
    }

    @Transactional
    public RegistrationResponse update(Long applicationId, RegistrationUpdateRequest req) {
        Registration r = find(applicationId);
        String iitId = clean(req.iitId());
        boolean firstIitId = iitId != null && r.getIitId() == null;
        // An IIT ID can't be replaced once set
        if (iitId != null && !firstIitId && !iitId.equals(r.getIitId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "IIT ID is already set");
        }
        r.update(req.physicalDocsVerified(), iitId, clean(req.partnerId()));
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        audit.log(actor, "REGISTRATION_UPDATED", "APPLICATION", r.getRefNo(), req.toString());
        if (firstIitId) {
            events.publishEvent(new Events.StudentRegistered(applicationId, r.getRefNo(), iitId));
        }
        return r.toResponse();
    }

    private Registration find(Long applicationId) {
        return repo.findByApplicationId(applicationId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found"));
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
