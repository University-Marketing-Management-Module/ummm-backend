package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.enquiry.dto.DuplicateCheckRequest;
import com.ummm.dev2.enquiry.dto.DuplicateCheckResponse;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.api.FlagApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Unit tests for {@link DuplicateCheckService}. FR-ENQ-02. */
@ExtendWith(MockitoExtension.class)
class DuplicateCheckServiceTest {

    @Mock private EnquiryRepository enquiryRepository;
    @Mock private FlagApi flagApi;
    @Mock private AuditApi auditApi;

    @InjectMocks private DuplicateCheckService service;

    @Test
    void ENQ02_exactEmailAndPhoneReturnsExistingDetails() {
        Enquiry existing = new Enquiry(
                "ENQ-1001", EntryPath.KNOW_PROCESS, SourceType.WEB,
                "Mr", "Kasun", "Perera", "18_OR_OVER",
                "kasun@example.com", "+94771234567", "EMAIL", true
        );
        when(enquiryRepository.findByEmailIgnoreCaseAndPhone("kasun@example.com", "+94771234567"))
                .thenReturn(List.of(existing));

        DuplicateCheckResponse res = service.check(new DuplicateCheckRequest("Kasun@Example.com", "+94771234567"));

        assertTrue(res.exactMatch());
        assertFalse(res.sharedContactDetected());
        assertEquals("ENQ-1001", res.matchedRefNo());
        assertEquals("Kasun", res.existingDetails().firstName());
    }

    @Test
    void ENQ02_sharedEmailOnlySignalsSharedContactWithoutExposingOtherDetails() {
        Enquiry other = new Enquiry(
                "ENQ-1002", EntryPath.NEED_COUNSELLOR, SourceType.EVENT,
                "Ms", "Nimali", "Silva", "18_OR_OVER",
                "family@example.com", "+94779999999", "EMAIL", true
        );
        when(enquiryRepository.findByEmailIgnoreCaseAndPhone("family@example.com", "+94771111111"))
                .thenReturn(List.of());
        when(enquiryRepository.findByEmailIgnoreCaseOrPhone("family@example.com", "+94771111111"))
                .thenReturn(List.of(other));

        DuplicateCheckResponse res = service.check(new DuplicateCheckRequest("family@example.com", "+94771111111"));

        assertFalse(res.exactMatch());
        assertTrue(res.sharedContactDetected());
        assertEquals("ENQ-1002", res.matchedRefNo());
        assertNull(res.existingDetails());
    }

    @Test
    void ENQ02_flagSharedContactsRaisesFlagAndAuditsUnlessExplicitlyLinked() {
        Enquiry other = new Enquiry(
                "ENQ-1003", EntryPath.NEED_COUNSELLOR,
                SourceType.WEB, "Ms", "A", "B", "18_OR_OVER",
                "shared@example.com", "+94770000001", "EMAIL", true
        );
        Enquiry saved = new Enquiry(
                "ENQ-1004", EntryPath.KNOW_PROCESS, SourceType.WEB,
                "Mr", "C", "D", "18_OR_OVER",
                "shared@example.com", "+94770000002", "PHONE", true
        );
        when(enquiryRepository.findByEmailIgnoreCaseOrPhone("shared@example.com", "+94770000002"))
                .thenReturn(List.of(other, saved));
        when(flagApi.raise(eq("ENQ-1004"), eq("ENQ-1003"), anyString())).thenReturn(77L);

        service.flagSharedContacts(saved);

        verify(flagApi).raise(eq("ENQ-1004"), eq("ENQ-1003"), contains("Shared email"));
        verify(auditApi).log(eq("SYSTEM"), eq("SHARED_CONTACT_FLAGGED"), eq("ENQUIRY"),
                eq("ENQ-1004"), contains("Flag 77"));
    }
}
