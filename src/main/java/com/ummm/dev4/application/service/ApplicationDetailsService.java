package com.ummm.dev4.application.service;

import com.ummm.dev4.application.dto.ApplicationDetailsRequest;
import com.ummm.dev4.application.dto.ApplicationDetailsResponse;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

// Reads and edits the personal and course details (FR-APP-05, FR-APP-12).
@Service
public class ApplicationDetailsService {

    private final ApplicationRepository applicationRepository;
    private final AuditApi auditApi;
    private final ApplicationService applicationService;

    public ApplicationDetailsService(ApplicationRepository applicationRepository,
                                     AuditApi auditApi,
                                     ApplicationService applicationService) {
        this.applicationRepository = applicationRepository;
        this.auditApi = auditApi;
        this.applicationService = applicationService;
    }

    // Reads an application. Staff reviewers need no token; everyone else needs one.
    @Transactional(readOnly = true)
    public ApplicationDetailsResponse getDetails(
            Long applicationId, String linkToken, String otpToken, boolean reviewer) {
        return toResponse(authorizedApplication(applicationId, linkToken, otpToken, reviewer));
    }

    // Replaces the details. Refused once an offer has been issued.
    @Transactional
    public ApplicationDetailsResponse updateDetails(
            Long applicationId, ApplicationDetailsRequest request,
            String linkToken, String otpToken, boolean reviewer) {

        Application application =
                authorizedApplication(applicationId, linkToken, otpToken, reviewer);

        if (application.isDetailsLocked()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The application can no longer be edited because an offer has been issued.");
        }

        // TODO: check programme, intake and study mode against CourseApi once DEV02's
        // real implementation is available.
        application.setAddress(clean(request.address()));
        application.setCountry(clean(request.country()));
        application.setBranch(clean(request.branch()));
        application.setProgramme(clean(request.programme()));
        application.setIntake(clean(request.intake()));
        application.setStudyMode(clean(request.studyMode()));
        applicationRepository.save(application);

        auditApi.log(reviewer ? "STAFF" : "APPLICANT", "APPLICATION_DETAILS_UPDATED",
                "APPLICATION", application.getRefNo(), "Application details updated");

        return toResponse(application);
    }

    // Staff reviewers get a 404 for an unknown ID. Everyone else gets the same 401
    // as an invalid token, so IDs cannot be probed.
    private Application authorizedApplication(
            Long applicationId, String linkToken, String otpToken, boolean reviewer) {

        Optional<Application> found = applicationRepository.findById(applicationId);

        if (reviewer) {
            return found.orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        }

        Application application = found.orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired token."));
        applicationService.verifyAccess(application.getRefNo(), linkToken, otpToken);
        return application;
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ApplicationDetailsResponse toResponse(Application a) {
        return new ApplicationDetailsResponse(
                a.getId(), a.getRefNo(), a.getStatus(), a.getDocumentStatus(),
                a.getAddress(), a.getCountry(), a.getBranch(), a.getProgramme(),
                a.getIntake(), a.getStudyMode(), a.isDetailsLocked(), a.missingDetails());
    }
}