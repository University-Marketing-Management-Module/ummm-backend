package com.ummm.dev4.application.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.dto.ApplicationPrefillResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationPrefillServiceTest {

    @Mock
    private EnquiryApi enquiryApi;

    @InjectMocks
    private ApplicationPrefillService prefillService;

    @Test
    void mapsEnquiryAndContactDetails() {
        when(enquiryApi.get("ENQ-1")).thenReturn(new EnquiryApi.EnquiryDto(
                "ENQ-1", "NEW", "WEB", "BSc in IT", "SOCIAL_MEDIA",
                "Mr", "Kamal", "Nuwan", "Silva", "ADULT", "Need fee details"));
        when(enquiryApi.contact("ENQ-1")).thenReturn(new EnquiryApi.ContactDto(
                "kamal@example.com", "+94771234567", "SMS",
                "Nimal Silva", "+94770000001", true, true, false));

        ApplicationPrefillResponse result = prefillService.prefill("ENQ-1");

        assertEquals("ENQ-1", result.refNo());
        assertEquals("Mr", result.title());
        assertEquals("Kamal", result.firstName());
        assertEquals("Nuwan", result.middleName());
        assertEquals("Silva", result.lastName());
        assertEquals("ADULT", result.ageGroup());
        assertEquals("kamal@example.com", result.email());
        assertEquals("+94771234567", result.phone());
        assertEquals("Nimal Silva", result.guardianName());
        assertEquals("+94770000001", result.guardianContact());
        assertEquals("SOCIAL_MEDIA", result.referralSource());
        assertEquals("BSc in IT", result.preferredProgramme());
        assertEquals("SMS", result.preferredContactMethod());
        assertEquals("Need fee details", result.helpMessage());
        assertTrue(result.marketingConsent());
        assertFalse(result.guardianConsent());
    }

    @Test
    void throwsNotFoundWhenEnquiryIsMissing() {
        when(enquiryApi.get("ENQ-X")).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> prefillService.prefill("ENQ-X"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(enquiryApi, never()).contact(any());
    }
}