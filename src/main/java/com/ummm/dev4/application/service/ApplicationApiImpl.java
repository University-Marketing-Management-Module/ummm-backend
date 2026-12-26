package com.ummm.dev4.application.service;

import com.ummm.dev4.application.api.ApplicationApi;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Implements the public ApplicationApi that other modules call.
@Service
public class ApplicationApiImpl implements ApplicationApi {

    private final ApplicationRepository applicationRepository;
    private final AuditApi auditApi;
    private final ApplicationService applicationService;

    public ApplicationApiImpl(ApplicationRepository applicationRepository,
                              AuditApi auditApi,
                              ApplicationService applicationService) {
        this.applicationRepository = applicationRepository;
        this.auditApi = auditApi;
        this.applicationService = applicationService;
    }

    // Returns one application by its database ID.
    @Override
    @Transactional(readOnly = true)
    public ApplicationDto get(Long applicationId) {
        return toDto(applicationRepository.findById(applicationId)
                .orElseThrow(ApplicationApiImpl::notFound));
    }

    // Returns one application by its enquiry reference number.
    @Override
    @Transactional(readOnly = true)
    public ApplicationDto byRefNo(String refNo) {
        return toDto(applicationRepository.findByRefNo(refNo)
                .orElseThrow(ApplicationApiImpl::notFound));
    }

    // Changes the application status and records it in the audit log.
    @Override
    @Transactional
    public void updateStatus(Long applicationId, String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status is required.");
        }
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(ApplicationApiImpl::notFound);

        application.setStatus(status);
        applicationRepository.save(application);

        auditApi.log("SYSTEM", "APPLICATION_STATUS_CHANGED", "APPLICATION",
                application.getRefNo(), "Status changed to " + status);
    }

    // Lists applications for staff review, newest first.
    // TODO: filter to submitted applications once the submit step defines statuses.
    @Override
    @Transactional(readOnly = true)
    public PageResponse<ApplicationDto> reviewQueue(int page, int size) {
        Page<Application> result = applicationRepository.findAll(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return new PageResponse<>(
                result.getContent().stream().map(ApplicationApiImpl::toDto).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements());
    }

    // The token must belong to the enquiry of this application (same check as the other applicant screens).
    @Override
    @Transactional(readOnly = true)
    public void requireAccess(Long applicationId, String linkToken, String otpToken) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(ApplicationApiImpl::notFound);
        applicationService.verifyAccess(application.getRefNo(), linkToken, otpToken);
    }

    private static ApplicationDto toDto(Application a) {
        return new ApplicationDto(a.getId(), a.getRefNo(), a.getStatus(), a.getDocumentStatus());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found.");
    }
}