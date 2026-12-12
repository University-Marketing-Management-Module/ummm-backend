package com.ummm.dev4.application.service;

import com.ummm.dev1.identity.api.ApplicantAccountApi;
import com.ummm.dev1.identity.api.DraftApi;
import com.ummm.dev1.identity.api.LinkTokenApi;
import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.dto.ApplicationSubmitRequest;
import com.ummm.dev4.application.dto.ApplicationSubmitResponse;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.events.Events;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Tests application submission without PostgreSQL.
@ExtendWith(MockitoExtension.class)
class ApplicationServiceSubmitTest {

    private static final String REF = "ENQ-TEST-001";

    @Mock private ApplicationRepository applicationRepository;
    @Mock private AuditApi auditApi;
    @Mock private LinkTokenApi linkTokenApi;
    @Mock private OtpApi otpApi;
    @Mock private EnquiryApi enquiryApi;
    @Mock private ApplicationPrefillService prefillService;
    @Mock private DraftApi draftApi;
    @Mock private ApplicantAccountApi applicantAccountApi;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ApplicationService applicationService;

    private static ApplicationSubmitRequest request(boolean guardianConsent) {
        return new ApplicationSubmitRequest("link-1", null, true, true, guardianConsent);
    }

    private static Application completeDraft() {
        Application application = new Application(REF);
        application.setAddress("12 Galle Road, Moratuwa");
        application.setCountry("Sri Lanka");
        application.setBranch("Colombo");
        application.setProgramme("BSc in IT");
        application.setIntake("September 2027");
        application.setStudyMode("Full time");
        return application;
    }

    private void validLinkTokenAndDraft(Application application) {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
        when(linkTokenApi.validate("link-1", TokenPurposes.APPLICATION_LINK))
                .thenReturn(Optional.of(
                        new LinkTokenApi.LinkTokenInfo(REF, TokenPurposes.APPLICATION_LINK)));
    }

    private void enquiryWithAgeGroup(String ageGroup) {
        when(enquiryApi.get(REF)).thenReturn(new EnquiryApi.EnquiryDto(
                REF, "NEW", "WEB", "BSc in IT", "WEB",
                "Mr", "Kamal", null, "Silva", ageGroup, "Need details"));
    }

    @Test
    void shouldSubmitCompleteAdultApplication() {
        Application application = completeDraft();
        validLinkTokenAndDraft(application);
        enquiryWithAgeGroup("18_OR_OVER");

        ApplicationSubmitResponse response =
                applicationService.submitApplication(1L, request(false));

        assertEquals("SUBMITTED", response.status());
        assertEquals(REF, response.refNo());
        assertNotNull(response.submittedAt());
        assertTrue(application.isPrivacyNoticeAccepted());
        verify(applicationRepository).save(application);
        verify(applicantAccountApi).createFromApplication(REF);
        verify(draftApi).markSubmitted(REF);
        verify(auditApi).log("SYSTEM", "APPLICATION_SUBMITTED", "APPLICATION",
                REF, "Application submitted");
        verify(eventPublisher).publishEvent(new Events.ApplicationSubmitted(null, REF));
    }

    @Test
    void shouldRejectInvalidToken() {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(completeDraft()));
        when(linkTokenApi.validate("link-1", TokenPurposes.APPLICATION_LINK))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.submitApplication(1L, request(false)));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verify(applicationRepository, never()).save(any());
        verifyNoInteractions(draftApi, applicantAccountApi, eventPublisher, auditApi);
    }

    @Test
    void unknownApplicationLooksLikeInvalidToken() {
        when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.submitApplication(99L, request(false)));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(draftApi, applicantAccountApi, eventPublisher, auditApi);
    }

    @Test
    void shouldRejectIncompleteDetails() {
        validLinkTokenAndDraft(new Application(REF));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.submitApplication(1L, request(false)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("address"));
        verify(applicationRepository, never()).save(any());
        verifyNoInteractions(draftApi, applicantAccountApi, eventPublisher);
    }

    @Test
    void shouldRequireGuardianConsentForUnder18() {
        validLinkTokenAndDraft(completeDraft());
        enquiryWithAgeGroup("UNDER_18");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.submitApplication(1L, request(false)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(applicationRepository, never()).save(any());
        verifyNoInteractions(draftApi, applicantAccountApi, eventPublisher);
    }

    @Test
    void shouldRecordGuardianConsentForUnder18() {
        Application application = completeDraft();
        validLinkTokenAndDraft(application);
        enquiryWithAgeGroup("UNDER_18");

        ApplicationSubmitResponse response =
                applicationService.submitApplication(1L, request(true));

        assertEquals("SUBMITTED", response.status());
        assertTrue(application.isGuardianConsent());
    }

    @Test
    void shouldRejectSecondSubmission() {
        Application application = completeDraft();
        application.submit(true, false);
        validLinkTokenAndDraft(application);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.submitApplication(1L, request(false)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(applicationRepository, never()).save(any());
        verifyNoInteractions(draftApi, applicantAccountApi, eventPublisher);
    }
}
