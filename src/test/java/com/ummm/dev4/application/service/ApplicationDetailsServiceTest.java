package com.ummm.dev4.application.service;

import com.ummm.dev4.application.dto.ApplicationDetailsRequest;
import com.ummm.dev4.application.dto.ApplicationDetailsResponse;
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

@ExtendWith(MockitoExtension.class)
class ApplicationDetailsServiceTest {

    private static final String REF = "ENQ-TEST-001";

    @Mock private ApplicationRepository applicationRepository;
    @Mock private AuditApi auditApi;
    @Mock private ApplicationService applicationService;

    @InjectMocks
    private ApplicationDetailsService detailsService;

    private static ApplicationDetailsRequest request() {
        return new ApplicationDetailsRequest(
                "  12 Galle Road  ", "Sri Lanka", "Colombo",
                "BSc in IT", "September 2027", " ");
    }

    @Test
    void applicantReadsDetailsWithValidToken() {
        Application application = new Application(REF);
        application.setAddress("12 Galle Road");
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

        ApplicationDetailsResponse response =
                detailsService.getDetails(1L, "link-1", null, false);

        assertEquals("12 Galle Road", response.address());
        assertFalse(response.detailsLocked());
        assertTrue(response.missingDetails().contains("country"));
        verify(applicationService).verifyAccess(REF, "link-1", null);
    }

    @Test
    void invalidTokenIsRejected() {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(new Application(REF)));
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired token."))
                .when(applicationService).verifyAccess(REF, "bad", null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> detailsService.getDetails(1L, "bad", null, false));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void unknownIdLooksLikeInvalidTokenForApplicants() {
        when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> detailsService.getDetails(99L, "link-1", null, false));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(applicationService);
    }

    @Test
    void reviewerReadsWithoutToken() {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(new Application(REF)));

        ApplicationDetailsResponse response =
                detailsService.getDetails(1L, null, null, true);

        assertEquals(REF, response.refNo());
        verifyNoInteractions(applicationService);
    }

    @Test
    void reviewerGetsNotFoundForUnknownId() {
        when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> detailsService.getDetails(99L, null, null, true));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void updateSavesCleanedValuesAndAudits() {
        Application application = new Application(REF);
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

        ApplicationDetailsResponse response =
                detailsService.updateDetails(1L, request(), "link-1", null, false);

        assertEquals("12 Galle Road", application.getAddress());
        assertNull(application.getStudyMode());
        assertEquals("12 Galle Road", response.address());
        verify(applicationRepository).save(application);
        verify(auditApi).log("APPLICANT", "APPLICATION_DETAILS_UPDATED", "APPLICATION",
                REF, "Application details updated");
    }

    @Test
    void reviewerUpdateIsAuditedAsStaff() {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(new Application(REF)));

        detailsService.updateDetails(1L, request(), null, null, true);

        verify(auditApi).log("STAFF", "APPLICATION_DETAILS_UPDATED", "APPLICATION",
                REF, "Application details updated");
        verifyNoInteractions(applicationService);
    }

    @Test
    void updateIsRefusedAfterOfferIssued() {
        Application application = new Application(REF);
        application.lockDetails();
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> detailsService.updateDetails(1L, request(), "link-1", null, false));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(applicationRepository, never()).save(any());
        verifyNoInteractions(auditApi);
    }
}