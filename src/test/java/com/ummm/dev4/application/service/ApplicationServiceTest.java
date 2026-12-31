package com.ummm.dev4.application.service;

import com.ummm.dev1.identity.api.LinkTokenApi;
import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.dto.ApplicationPrefillResponse;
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

    private static final String REF = "ENQ-TEST-001";

    @Mock private ApplicationRepository applicationRepository;
    @Mock private AuditApi auditApi;
    @Mock private LinkTokenApi linkTokenApi;
    @Mock private OtpApi otpApi;
    @Mock private EnquiryApi enquiryApi;
    @Mock private ApplicationPrefillService prefillService;

    @InjectMocks
    private ApplicationService applicationService;

    private static ApplicationStartRequest linkRequest() {
        return new ApplicationStartRequest(REF, "link-1", null);
    }

    private static ApplicationStartRequest otpRequest() {
        return new ApplicationStartRequest(REF, null, "otp-1");
    }

    private void validLinkToken() {
        when(linkTokenApi.validate("link-1", TokenPurposes.APPLICATION_LINK))
                .thenReturn(Optional.of(
                        new LinkTokenApi.LinkTokenInfo(REF, TokenPurposes.APPLICATION_LINK)));
    }

    private void newApplicationWillBeSaved(ApplicationPrefillResponse prefill) {
        when(prefillService.prefill(REF)).thenReturn(prefill);
        when(applicationRepository.findByRefNo(REF)).thenReturn(Optional.empty());
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldCreateDraftWithValidLinkToken() {
        validLinkToken();
        ApplicationPrefillResponse prefill = mock(ApplicationPrefillResponse.class);
        newApplicationWillBeSaved(prefill);

        ApplicationStartResponse response = applicationService.startApplication(linkRequest());

        assertEquals(REF, response.refNo());
        assertEquals("DRAFT", response.status());
        assertEquals("NOT_STARTED", response.documentStatus());
        assertSame(prefill, response.prefill());
        verify(applicationRepository).save(any(Application.class));
        verify(auditApi).log("SYSTEM", "APPLICATION_CREATED", "APPLICATION",
                REF, "Application draft created");
    }

    @Test
    void shouldCreateDraftWhenOtpTargetMatchesEnquiryEmail() {
        when(otpApi.validate("otp-1", TokenPurposes.START_APPLICATION))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo(
                        "EMAIL", "Sample.Applicant@example.com",
                        TokenPurposes.START_APPLICATION)));
        when(enquiryApi.contact(REF)).thenReturn(new EnquiryApi.ContactDto(
                "sample.applicant@example.com", "+94770000000", "EMAIL",
                null, null, true, false, false));
        newApplicationWillBeSaved(mock(ApplicationPrefillResponse.class));

        ApplicationStartResponse response = applicationService.startApplication(otpRequest());

        assertEquals("DRAFT", response.status());
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void shouldRejectInvalidLinkToken() {
        when(linkTokenApi.validate("link-1", TokenPurposes.APPLICATION_LINK))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.startApplication(linkRequest()));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(prefillService, auditApi);
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void shouldRejectLinkTokenIssuedForAnotherEnquiry() {
        when(linkTokenApi.validate("link-1", TokenPurposes.APPLICATION_LINK))
                .thenReturn(Optional.of(new LinkTokenApi.LinkTokenInfo(
                        "ENQ-OTHER", TokenPurposes.APPLICATION_LINK)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.startApplication(linkRequest()));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(prefillService, auditApi);
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void shouldRejectOtpTokenForAnotherContact() {
        when(otpApi.validate("otp-1", TokenPurposes.START_APPLICATION))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo(
                        "EMAIL", "someone.else@example.com",
                        TokenPurposes.START_APPLICATION)));
        when(enquiryApi.contact(REF)).thenReturn(new EnquiryApi.ContactDto(
                "sample.applicant@example.com", "+94770000000", "EMAIL",
                null, null, true, false, false));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.startApplication(otpRequest()));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(prefillService, auditApi);
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void shouldReturnExistingApplicationInsteadOfCreatingAnother() {
        validLinkToken();
        ApplicationPrefillResponse prefill = mock(ApplicationPrefillResponse.class);
        when(prefillService.prefill(REF)).thenReturn(prefill);
        when(applicationRepository.findByRefNo(REF))
                .thenReturn(Optional.of(new Application(REF)));

        ApplicationStartResponse response = applicationService.startApplication(linkRequest());

        assertEquals(REF, response.refNo());
        assertEquals("DRAFT", response.status());
        assertSame(prefill, response.prefill());
        verify(applicationRepository, never()).save(any());
        verifyNoInteractions(auditApi);
    }

    @Test
    void shouldNotReturnExistingApplicationWithoutAValidToken() {
        when(linkTokenApi.validate("link-1", TokenPurposes.APPLICATION_LINK))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.startApplication(linkRequest()));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verify(applicationRepository, never()).findByRefNo(any());
    }
}