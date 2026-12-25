package com.ummm.dev2.enquiry.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import com.ummm.dev2.enquiry.entity.PendingProgrammeMatch;
import com.ummm.dev2.enquiry.repository.EnquiryGuardianRepository;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev2.enquiry.repository.PendingProgrammeMatchRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for {@link EnquiryRetentionApiImpl} (12-month retention policy, FR-ENQ-01). */
@ExtendWith(MockitoExtension.class)
class EnquiryRetentionApiImplTest {

    @Mock private EnquiryRepository enquiryRepository;
    @Mock private EnquiryGuardianRepository guardianRepository;
    @Mock private PendingProgrammeMatchRepository pendingMatchRepository;
    @Mock private AuditApi auditApi;

    private EnquiryRetentionApiImpl retentionApi;

    @BeforeEach
    void setUp() {
        retentionApi = new EnquiryRetentionApiImpl(
                enquiryRepository, guardianRepository, pendingMatchRepository, auditApi, new ObjectMapper());
    }

    @Test
    void ENQ01_findInactiveExportDeleteAndRestoreWorkEndToEnd() {
        Instant cutoff = Instant.parse("2025-12-26T00:00:00Z");
        Enquiry e = new Enquiry("ENQ-1044", EntryPath.NEED_COUNSELLOR, SourceType.EVENT,
                "Mr", "Amal", "Fernando", "UNDER_18", "amal@example.com", "+94771234567", "EMAIL", true);
        e.setProgramme("Data Science");
        EnquiryGuardian g = new EnquiryGuardian(e, "Saman Fernando", "FATHER", "+94779876543", null, true, true);
        PendingProgrammeMatch p = new PendingProgrammeMatch(e, "Data Science");

        when(enquiryRepository.findByUpdatedAtBefore(cutoff)).thenReturn(List.of(e));
        assertEquals(List.of("ENQ-1044"), retentionApi.findInactive(cutoff));

        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(e));
        when(guardianRepository.findByEnquiryId(any())).thenReturn(Optional.of(g));
        when(pendingMatchRepository.findByEnquiryId(any())).thenReturn(Optional.of(p));

        String exported = retentionApi.export("ENQ-1044");
        assertTrue(exported.contains("ENQ-1044"));
        assertTrue(exported.contains("Saman Fernando"));
        assertTrue(exported.contains("Data Science"));

        retentionApi.delete("ENQ-1044");
        verify(enquiryRepository).delete(e);
        verify(auditApi).log(eq("SYSTEM"), eq("ENQUIRY_RETENTION_DELETED"), eq("ENQUIRY"), eq("ENQ-1044"), any());

        when(enquiryRepository.existsByRefNo("ENQ-1044")).thenReturn(false);
        when(enquiryRepository.save(any(Enquiry.class))).thenAnswer(inv -> inv.getArgument(0));
        retentionApi.restore(exported);
        verify(guardianRepository).save(any(EnquiryGuardian.class));
        verify(pendingMatchRepository).save(any(PendingProgrammeMatch.class));
        verify(auditApi).log(eq("SYSTEM"), eq("ENQUIRY_RETENTION_RESTORED"), eq("ENQUIRY"), eq("ENQ-1044"), any());
    }
}
