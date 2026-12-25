package com.ummm.dev2.enquiry.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.dto.EnquiryStatusRequest;
import com.ummm.dev2.enquiry.dto.EnquiryStatusResponse;
import com.ummm.dev2.enquiry.dto.StartApplicationResponse;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Unit tests for {@link EnquiryStatusService} (FR-ENQ-09, FR-PORT-04, FR-RTE-08). */
@ExtendWith(MockitoExtension.class)
class EnquiryStatusServiceTest {

    @Mock private EnquiryRepository enquiryRepository;
    @Mock private OtpApi otpApi;
    @Mock private AuditApi auditApi;

    @InjectMocks private EnquiryStatusService service;

    private Enquiry sample() {
        Enquiry e = new Enquiry("ENQ-1044", EntryPath.KNOW_PROCESS, SourceType.WEB,
                "Mr", "Kasun", "Perera", "18_OR_OVER", "kasun@example.com", "+94771234567", "EMAIL", true);
        e.setProgramme("BSc Computer Science");
        e.setStatus("ASSIGNED");
        return e;
    }

    @Test
    void ENQ09_trackStatusReturnsEnquiryStatusWhenEmailOtpMatches() {
        when(otpApi.validate("tok-1", TokenPurposes.ENQUIRY_STATUS))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo("EMAIL", "kasun@example.com", TokenPurposes.ENQUIRY_STATUS)));
        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(sample()));

        EnquiryStatusResponse res = service.trackStatus(new EnquiryStatusRequest("ENQ-1044", "tok-1"));

        assertEquals("ENQ-1044", res.refNo());
        assertEquals("ASSIGNED", res.status());
        assertEquals("BSc Computer Science", res.programme());
    }

    @Test
    void ENQ09_trackStatusRejectsMismatchedContactWith403() {
        when(otpApi.validate("tok-other", TokenPurposes.ENQUIRY_STATUS))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo("EMAIL", "someone@else.com", TokenPurposes.ENQUIRY_STATUS)));
        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(sample()));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.trackStatus(new EnquiryStatusRequest("ENQ-1044", "tok-other")));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void PORT04_startApplicationReturnsUrlAndAuditsWhenOtpValid() {
        when(otpApi.validate("tok-app", TokenPurposes.START_APPLICATION))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo("SMS", "+94771234567", TokenPurposes.START_APPLICATION)));
        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(sample()));

        StartApplicationResponse res = service.startApplication("ENQ-1044", "tok-app");

        assertEquals("ENQ-1044", res.refNo());
        assertEquals("/apply?refNo=ENQ-1044", res.applicationUrl());
        verify(auditApi).log("PUBLIC", "ENQUIRY_APPLICATION_STARTED", "ENQUIRY", "ENQ-1044",
                "Start application link issued");
    }

    @Test
    void PORT04_startApplicationRejectsInvalidOtpWith401() {
        when(otpApi.validate("bad", TokenPurposes.START_APPLICATION)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.startApplication("ENQ-1044", "bad"));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}
