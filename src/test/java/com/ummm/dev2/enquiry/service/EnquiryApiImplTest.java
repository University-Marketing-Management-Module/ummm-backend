package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.api.EnquiryApi.ContactDto;
import com.ummm.dev2.enquiry.api.EnquiryApi.EnquiryDto;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Unit tests for database-backed {@link EnquiryApiImpl} (FR-ENQ-01 to FR-ENQ-10). */
@ExtendWith(MockitoExtension.class)
class EnquiryApiImplTest {

    @Mock private EnquiryRepository enquiryRepository;
    @Mock private EnquiryGuardianRepository guardianRepository;
    @Mock private EnquiryService enquiryService;
    @Mock private AuditApi auditApi;

    @InjectMocks private EnquiryApiImpl api;

    private Enquiry makeEnquiry(String refNo, EntryPath path, SourceType source, String ageGroup, String programme) {
        Enquiry e = new Enquiry(refNo, path, source, "Mr", "Kasun", "Perera",
                ageGroup, "kasun@example.com", "+94771234567", "EMAIL", true);
        e.setProgramme(programme);
        e.setMarketingConsent(true);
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
        assertEquals("Saman Perera", contact.guardianName());
        assertTrue(contact.guardianConsent());
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchUsesDatabaseSpecificationAndPageable_FR_ENQ_06() {
        Enquiry e2 = makeEnquiry("ENQ-1045", EntryPath.NEED_COUNSELLOR, SourceType.CAMPAIGN, "18_OR_OVER", "SE");
        when(enquiryRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(e2), PageRequest.of(0, 10), 1));

        PageResponse<EnquiryDto> filtered = api.search(Map.of("source", "CAMPAIGN", "year", "2027"), 0, 10);

        assertEquals(1, filtered.totalElements());
        assertEquals("ENQ-1045", filtered.content().get(0).refNo());
        verify(enquiryRepository, never()).findAll();
    }

    @Test
    void createByStaffRejectsMissingFieldsAndDelegatesWhenValid_FR_ENQ_06() {
        assertThrows(IllegalArgumentException.class, () -> api.createByStaff(Map.of("firstName", "Ruwan")));
        verifyNoInteractions(enquiryService);

        when(enquiryService.createStaffEnquiry(any(), eq("STAFF")))
                .thenReturn(new EnquiryCreateResponse("ENQ-1046", "NEW", false, "notice"));

        String refNo = api.createByStaff(Map.of(
                "title", "Mr",
                "firstName", "Ruwan",
                "lastName", "Jayasinghe",
                "ageGroup", "18_OR_OVER",
                "source", "EVENT",
                "phone", "0771234567",
                "email", "ruwan@example.com",
                "preferredContactMethod", "PHONE",
                "entryPath", "NEED_COUNSELLOR",
                "contactConsent", true
        ));

        assertEquals("ENQ-1046", refNo);
        verify(enquiryService).createStaffEnquiry(any(), eq("STAFF"));
    }

    @Test
    void updateStatusAllowsKnownStatusesAndRejectsUnknown_FR_ENQ_09() {
        assertThrows(IllegalArgumentException.class, () -> api.updateStatus("ENQ-1044", "CANCELLED"));

        Enquiry stored = makeEnquiry("ENQ-1044", EntryPath.NEED_COUNSELLOR, SourceType.WEB, "18_OR_OVER", "CS");
        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(stored));

        api.updateStatus("ENQ-1044", "rejected");

        assertEquals("REJECTED", stored.getStatus());
        verify(enquiryRepository).save(stored);
        verify(auditApi).log("SYSTEM", "ENQUIRY_STATUS_CHANGED", "ENQUIRY", "ENQ-1044",
                "Status changed to REJECTED");
    }

    @Test
    void statisticsUsesDatabaseGroupByQueries_FR_ENQ_06() {
        when(enquiryRepository.countBySource()).thenReturn(List.of(
                new Object[]{"WEB", 2L},
                new Object[]{"CAMPAIGN", 1L}
        ));

        Map<String, Long> bySource = api.statistics("source");
        assertEquals(2L, bySource.get("WEB"));
        assertEquals(1L, bySource.get("CAMPAIGN"));
        verify(enquiryRepository, never()).findAll();
    }
}
