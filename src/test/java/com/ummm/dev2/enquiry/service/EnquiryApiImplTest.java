package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.api.EnquiryApi.ContactDto;
import com.ummm.dev2.enquiry.api.EnquiryApi.EnquiryDto;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import com.ummm.dev2.enquiry.repository.EnquiryGuardianRepository;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import com.ummm.shared.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for the database-backed {@link EnquiryApiImpl} (FR-ENQ-01 to FR-ENQ-10). */
@ExtendWith(MockitoExtension.class)
class EnquiryApiImplTest {

    @Mock private EnquiryRepository enquiryRepository;
    @Mock private EnquiryGuardianRepository guardianRepository;
    @Mock private AuditApi auditApi;

    @InjectMocks private EnquiryApiImpl api;

    private Enquiry makeEnquiry(String refNo, EntryPath path, SourceType source, String ageGroup, String programme) {
        Enquiry e = new Enquiry(refNo, path, source, "Mr", "Kasun", "Perera",
                ageGroup, "kasun@example.com", "+94771234567", "EMAIL", true);
        e.setProgramme(programme);
        e.setMarketingConsent(true);
        e.setIntake("September 2027");
        e.setIntakeYear(2027);
        return e;
    }

    @Test
    void getReturnsStoredEnquiryAndThrows404WhenMissing_FR_ENQ_01() {
        Enquiry stored = makeEnquiry("ENQ-1044", EntryPath.KNOW_PROCESS, SourceType.CAMPAIGN, "18_OR_OVER", "CS");
        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(stored));
        when(enquiryRepository.findByRefNo("ENQ-9999")).thenReturn(Optional.empty());

        EnquiryDto dto = api.get("ENQ-1044");
        assertEquals("ENQ-1044", dto.refNo());
        assertEquals("KNOW_PROCESS", dto.entryPath());
        assertEquals("CAMPAIGN", dto.source());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> api.get("ENQ-9999"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void contactReturnsGuardianForUnder18_FR_ENQ_07() {
        Enquiry stored = makeEnquiry("ENQ-1045", EntryPath.NEED_COUNSELLOR, SourceType.EVENT, "UNDER_18", "DS");
        EnquiryGuardian guardian = new EnquiryGuardian(
                stored, "Saman Perera", "FATHER", "+94779876543", "saman@example.com", true, true);
        when(enquiryRepository.findByRefNo("ENQ-1045")).thenReturn(Optional.of(stored));
        when(guardianRepository.findByEnquiryId(any())).thenReturn(Optional.of(guardian));

        ContactDto contact = api.contact("ENQ-1045");
        assertEquals("kasun@example.com", contact.email());
        assertEquals("Saman Perera", contact.guardianName());
        assertEquals("+94779876543", contact.guardianContact());
        assertTrue(contact.guardianConsent());
    }

    @Test
    void searchFiltersAndPagesDatabaseRows_FR_ENQ_06() {
        Enquiry e1 = makeEnquiry("ENQ-1044", EntryPath.KNOW_PROCESS, SourceType.WEB, "18_OR_OVER", "CS");
        Enquiry e2 = makeEnquiry("ENQ-1045", EntryPath.NEED_COUNSELLOR, SourceType.CAMPAIGN, "18_OR_OVER", "SE");
        when(enquiryRepository.findAll()).thenReturn(List.of(e1, e2));

        PageResponse<EnquiryDto> filtered = api.search(Map.of("source", "CAMPAIGN", "year", "2027"), 0, 10);
        assertEquals(1, filtered.totalElements());
        assertEquals("ENQ-1045", filtered.content().get(0).refNo());
    }

    @Test
    void createByStaffUsesSequenceSavesAndAudits_FR_ENQ_06() {
        when(enquiryRepository.nextRefNumber()).thenReturn(1046L);
        when(enquiryRepository.save(any(Enquiry.class))).thenAnswer(inv -> inv.getArgument(0));

        String refNo = api.createByStaff(Map.of(
                "firstName", "Ruwan",
                "lastName", "Jayasinghe",
                "source", "EVENT",
                "programme", "BSc Computer Science",
                "email", "ruwan@example.com"
        ));

        assertEquals("ENQ-1046", refNo);
        verify(enquiryRepository).save(any(Enquiry.class));
        verify(auditApi).log(eq("STAFF"), eq("ENQUIRY_CREATED"), eq("ENQUIRY"), eq("ENQ-1046"), any());
    }

    @Test
    void updateStatusSavesAndAudits_FR_ENQ_09() {
        Enquiry stored = makeEnquiry("ENQ-1044", EntryPath.NEED_COUNSELLOR, SourceType.WEB, "18_OR_OVER", "CS");
        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(stored));

        api.updateStatus("ENQ-1044", "ASSIGNED");

        assertEquals("ASSIGNED", stored.getStatus());
        verify(enquiryRepository).save(stored);
        verify(auditApi).log("SYSTEM", "ENQUIRY_STATUS_CHANGED", "ENQUIRY", "ENQ-1044",
                "Status changed to ASSIGNED");
    }

    @Test
    void statisticsGroupsDatabaseRowsBySource_FR_ENQ_06() {
        when(enquiryRepository.findAll()).thenReturn(List.of(
                makeEnquiry("ENQ-1044", EntryPath.KNOW_PROCESS, SourceType.WEB, "18_OR_OVER", "CS"),
                makeEnquiry("ENQ-1045", EntryPath.NEED_COUNSELLOR, SourceType.CAMPAIGN, "18_OR_OVER", "SE"),
                makeEnquiry("ENQ-1046", EntryPath.NEED_COUNSELLOR, SourceType.WEB, "18_OR_OVER", "DS")
        ));

        Map<String, Long> bySource = api.statistics("source");
        assertEquals(2L, bySource.get("WEB"));
        assertEquals(1L, bySource.get("CAMPAIGN"));
    }
}
