package com.ummm.dev2.enquiry.service;

import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev2.enquiry.dto.EnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.dto.GuardianRequest;
import com.ummm.dev2.enquiry.entity.Enquiry;
import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import com.ummm.dev2.enquiry.entity.PendingProgrammeMatch;
import com.ummm.dev2.enquiry.repository.EnquiryGuardianRepository;
import com.ummm.dev2.enquiry.repository.EnquiryRepository;
import com.ummm.dev2.enquiry.repository.PendingProgrammeMatchRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.api.AssignmentApi;
import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import com.ummm.shared.events.Events;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit tests for {@link EnquiryService} covering database save without OTP checking (FR-ENQ-01 to FR-ENQ-08). */
@ExtendWith(MockitoExtension.class)
class EnquiryServiceTest {

    @Mock private EnquiryRepository enquiryRepository;
    @Mock private EnquiryGuardianRepository guardianRepository;
    @Mock private PendingProgrammeMatchRepository pendingMatchRepository;
    @Mock private CourseApi courseApi;
    @Mock private AssignmentApi assignmentApi;
    @Mock private AuditApi auditApi;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks private EnquiryService service;

    @BeforeEach
    void setUp() {
        lenient().when(enquiryRepository.nextRefNumber()).thenReturn(1044L);
        lenient().when(enquiryRepository.save(any(Enquiry.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private EnquiryCreateRequest makeRequest(EntryPath path, String ageGroup, boolean consent,
                                             String programmeId, String programme, GuardianRequest guardian) {
        return new EnquiryCreateRequest(
                "Mr", "Kasun", null, "Perera", ageGroup,
                SourceType.CAMPAIGN, "+94771234567", "kasun@example.com",
                "Need fee info", programmeId, programme, "September 2027", 2027,
                "EMAIL", path, consent, true,
                null, null, "CMP-1", 5L, null, guardian
        );
    }

    @Test
    void ENQ05_knowProcessSavesWithoutOtpSkipsAutoAssignAndPublishesEventAndAudit() {
        when(courseApi.getCourse("CS-BSC")).thenReturn(new CourseApi.CourseDto("CS-BSC", "BSc Computer Science"));

        EnquiryCreateResponse res = service.createPublicEnquiry(
                makeRequest(EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "CS-BSC", "BSc Computer Science", null));

        assertEquals("ENQ-1044", res.refNo());
        assertEquals("NEW", res.status());
        assertFalse(res.pendingProgrammeMatch());
        assertNotNull(res.deletionNotice());
        verify(assignmentApi, never()).autoAssign(anyString(), any());
        verify(pendingMatchRepository, never()).save(any());
        verify(eventPublisher).publishEvent(new Events.EnquiryCreated("ENQ-1044", "KNOW_PROCESS"));
        verify(auditApi).log(eq("PUBLIC"), eq("ENQUIRY_CREATED"), eq("ENQUIRY"), eq("ENQ-1044"), anyString());
    }

    @Test
    void ENQ05_needCounsellorCallsAutoAssignAndSetsStatusAssigned() {
        when(courseApi.getCourse("CS-BSC")).thenReturn(new CourseApi.CourseDto("CS-BSC", "BSc Computer Science"));
        when(assignmentApi.autoAssign("ENQ-1044", "CS-BSC")).thenReturn(42L);

        EnquiryCreateResponse res = service.createPublicEnquiry(
                makeRequest(EntryPath.NEED_COUNSELLOR, "18_OR_OVER", true, "CS-BSC", "BSc Computer Science", null));

        assertEquals("ENQ-1044", res.refNo());
        assertEquals("ASSIGNED", res.status());
        verify(assignmentApi).autoAssign("ENQ-1044", "CS-BSC");
    }

    @Test
    void ENQ03_rejectsSubmissionWithoutContactConsent() {
        assertThrows(IllegalArgumentException.class, () -> service.createPublicEnquiry(
                makeRequest(EntryPath.KNOW_PROCESS, "18_OR_OVER", false, "CS-BSC", "CS", null)));
        verify(enquiryRepository, never()).save(any());
    }

    @Test
    void ENQ07_under18RequiresGuardianAndConsentAndSavesGuardianRow() {
        assertThrows(IllegalArgumentException.class, () -> service.createPublicEnquiry(
                makeRequest(EntryPath.KNOW_PROCESS, "UNDER_18", true, "CS-BSC", "CS", null)));

        when(courseApi.getCourse("CS-BSC")).thenReturn(new CourseApi.CourseDto("CS-BSC", "BSc Computer Science"));
        GuardianRequest guardian = new GuardianRequest(
                "Saman Perera", "FATHER", "+94779876543", "saman@example.com", true, true);

        service.createPublicEnquiry(
                makeRequest(EntryPath.KNOW_PROCESS, "UNDER_18", true, "CS-BSC", "CS", guardian));

        verify(guardianRepository).save(any(EnquiryGuardian.class));
    }

    @Test
    void ENQ08_freeTextOrIitOutageCreatesPendingProgrammeMatchRow() {
        // Case 1: no programmeId picked (free-text)
        EnquiryCreateResponse freeTextRes = service.createPublicEnquiry(
                makeRequest(EntryPath.KNOW_PROCESS, "18_OR_OVER", true, null, "Data Science", null));
        assertTrue(freeTextRes.pendingProgrammeMatch());
        assertEquals("PENDING_PROGRAMME_MATCH", freeTextRes.status());

        // Case 2: IIT outage (503)
        when(courseApi.getCourse("CS-BSC"))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "IIT down"));
        EnquiryCreateResponse outageRes = service.createPublicEnquiry(
                makeRequest(EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "CS-BSC", "Computer Science", null));
        assertTrue(outageRes.pendingProgrammeMatch());
        assertEquals("PENDING_PROGRAMME_MATCH", outageRes.status());
        verify(pendingMatchRepository, times(2)).save(any(PendingProgrammeMatch.class));
    }
}
