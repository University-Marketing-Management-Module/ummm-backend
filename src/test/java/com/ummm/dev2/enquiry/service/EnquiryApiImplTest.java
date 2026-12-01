package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.api.EnquiryApi.ContactDto;
import com.ummm.dev2.enquiry.api.EnquiryApi.EnquiryDto;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

/** Unit tests for the Sprint 1 EnquiryApi stub (FR-ENQ-01 to FR-ENQ-10). */
@ExtendWith(MockitoExtension.class)
class EnquiryApiImplTest {

    @Mock
    private AuditApi auditApi;

    @InjectMocks
    private EnquiryApiImpl api;

    @Test
    void getReturnsSeededSampleAndFallbackForUnknownRefNo_FR_ENQ_01() {
        EnquiryDto seeded = api.get("ENQ-1042");
        assertEquals("ENQ-1042", seeded.refNo());
        assertEquals("KNOW_PROCESS", seeded.entryPath());

        EnquiryDto fallback = api.get("ENQ-9999");
        assertEquals("ENQ-9999", fallback.refNo());
        assertEquals("NEW", fallback.status());
    }

    @Test
    void contactReturnsGuardianForUnder18AndFallbackForUnknown_FR_ENQ_07() {
        ContactDto under18 = api.contact("ENQ-1043");
        assertEquals("Saman Fernando", under18.guardianName());
        assertTrue(under18.guardianConsent());

        ContactDto fallback = api.contact("ENQ-9999");
        assertNotNull(fallback.email());
        assertTrue(fallback.contactConsent());
    }

    @Test
    void searchFiltersAndPagesResults_FR_ENQ_06() {
        PageResponse<EnquiryDto> filtered = api.search(Map.of("source", "CAMPAIGN"), 0, 10);
        assertEquals(1, filtered.totalElements());
        assertEquals("ENQ-1042", filtered.content().get(0).refNo());
    }

    @Test
    void createByStaffStoresEnquiryAndAudits_FR_ENQ_06() {
        String refNo = api.createByStaff(Map.of(
                "firstName", "Ruwan",
                "lastName", "Jayasinghe",
                "source", "EVENT",
                "programme", "BSc Computer Science",
                "email", "ruwan@example.com"
        ));

        assertTrue(refNo.startsWith("ENQ-"));
        EnquiryDto created = api.get(refNo);
        assertEquals("Ruwan", created.firstName());
        assertEquals("EVENT", created.source());
        assertEquals("ruwan@example.com", api.contact(refNo).email());
        verify(auditApi).log("STAFF", "ENQUIRY_CREATED", "ENQUIRY", refNo,
                "Stub staff enquiry created (source=EVENT)");
    }

    @Test
    void updateStatusUpdatesRecordAndAudits_FR_ENQ_09() {
        api.updateStatus("ENQ-1", "ASSIGNED");

        assertEquals("ASSIGNED", api.get("ENQ-1").status());
        verify(auditApi).log("SYSTEM", "ENQUIRY_STATUS_CHANGED", "ENQUIRY", "ENQ-1",
                "Status changed to ASSIGNED");
    }

    @Test
    void statisticsGroupsByRequestedField_FR_ENQ_06() {
        Map<String, Long> bySource = api.statistics("source");
        assertEquals(1L, bySource.get("WEB"));
        assertEquals(1L, bySource.get("CAMPAIGN"));
        assertEquals(1L, bySource.get("EVENT"));
    }
}
