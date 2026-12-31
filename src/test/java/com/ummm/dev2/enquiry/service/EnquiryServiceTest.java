package com.ummm.dev2.enquiry.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev2.enquiry.dto.EnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.EnquiryCreateResponse;
import com.ummm.dev2.enquiry.dto.GuardianRequest;
import com.ummm.dev2.enquiry.dto.StaffEnquiryCreateRequest;
import com.ummm.dev2.enquiry.dto.UpdateProgrammeMatchRequest;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit tests for {@link EnquiryService} covering OTP edge cases, phone normalization, and FR-ENQ-01 to FR-ENQ-08. */
@ExtendWith(MockitoExtension.class)
class EnquiryServiceTest {

    @Mock private EnquiryRepository enquiryRepository;
    @Mock private EnquiryGuardianRepository guardianRepository;
    @Mock private PendingProgrammeMatchRepository pendingMatchRepository;
    @Mock private DuplicateCheckService duplicateCheckService;
    @Mock private CourseApi courseApi;
    @Mock private OtpApi otpApi;
    @Mock private AssignmentApi assignmentApi;
    @Mock private AuditApi auditApi;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks private EnquiryService service;

    @BeforeEach
    void setUp() {
        lenient().when(enquiryRepository.nextRefNumber()).thenReturn(1044L);
        lenient().when(enquiryRepository.save(any(Enquiry.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void stubValidOtp() {
        when(otpApi.validate("email-tok", TokenPurposes.ENQUIRY_SUBMIT))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo("EMAIL", "kasun@example.com", TokenPurposes.ENQUIRY_SUBMIT)));
        when(otpApi.validate("phone-tok", TokenPurposes.ENQUIRY_SUBMIT))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo("SMS", "+94771234567", TokenPurposes.ENQUIRY_SUBMIT)));
    }

    private EnquiryCreateRequest makeRequest(EntryPath path, String ageGroup, boolean consent,
                                             String phone, String emailTok, String phoneTok,
                                             String programmeId, String programme, GuardianRequest guardian) {
        return new EnquiryCreateRequest(
                "Mr", "Kasun", null, "Perera", ageGroup,
                SourceType.CAMPAIGN, phone, "kasun@example.com",
                "Need fee info", programmeId, programme, "September 2027", 2027,
                "EMAIL", path, consent, true,
                emailTok, phoneTok, "CMP-1", 5L, null, guardian
        );
    }

    @Test
    void ENQ04_ENQ05_successfulSubmitNormalizesLocalPhoneValidatesOtpFlagsDuplicatesAndSkipsAutoAssign() {
        stubValidOtp();
        when(courseApi.getCourse("CS-BSC")).thenReturn(new CourseApi.CourseDto("CS-BSC", "BSc Computer Science"));

        EnquiryCreateResponse res = service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "077 123 4567",
                "email-tok", "phone-tok", "CS-BSC", "BSc Computer Science", null));

        assertEquals("ENQ-1044", res.refNo());
        assertEquals("NEW", res.status());
        assertFalse(res.pendingProgrammeMatch());

        ArgumentCaptor<Enquiry> savedCaptor = ArgumentCaptor.forClass(Enquiry.class);
        verify(enquiryRepository).save(savedCaptor.capture());
        assertEquals("+94771234567", savedCaptor.getValue().getPhone());

        verify(duplicateCheckService).flagSharedContacts(any(Enquiry.class));
        verify(assignmentApi, never()).autoAssign(anyString(), any());
        verify(eventPublisher).publishEvent(new Events.EnquiryCreated("ENQ-1044", "KNOW_PROCESS"));
        verify(auditApi).log(eq("PUBLIC"), eq("ENQUIRY_CREATED"), eq("ENQUIRY"), eq("ENQ-1044"), anyString());
    }

    @Test
    void ENQ04_rejectsMissingOrWrongPurposeOtpToken() {
        when(otpApi.validate(null, TokenPurposes.ENQUIRY_SUBMIT)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "+94771234567",
                null, "phone-tok", "CS-BSC", "CS", null)));

        // Token issued for ENQUIRY_STATUS fails validation against ENQUIRY_SUBMIT
        when(otpApi.validate("status-tok", TokenPurposes.ENQUIRY_SUBMIT)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "+94771234567",
                "status-tok", "phone-tok", "CS-BSC", "CS", null)));

        verify(enquiryRepository, never()).save(any());
    }

    @Test
    void ENQ04_rejectsWrongTargetAndWrongChannelOtpTokens() {
        // Wrong email target
        when(otpApi.validate("wrong-target-tok", TokenPurposes.ENQUIRY_SUBMIT))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo("EMAIL", "other@example.com", TokenPurposes.ENQUIRY_SUBMIT)));
        assertThrows(IllegalArgumentException.class, () -> service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "+94771234567",
                "wrong-target-tok", "phone-tok", "CS-BSC", "CS", null)));

        // Wrong channel (EMAIL token passed as phoneOtpToken)
        when(otpApi.validate("email-tok", TokenPurposes.ENQUIRY_SUBMIT))
                .thenReturn(Optional.of(new OtpApi.OtpTokenInfo("EMAIL", "kasun@example.com", TokenPurposes.ENQUIRY_SUBMIT)));
        assertThrows(IllegalArgumentException.class, () -> service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "+94771234567",
                "email-tok", "email-tok", "CS-BSC", "CS", null)));

        verify(enquiryRepository, never()).save(any());
    }

    @Test
    void ENQ05_needCounsellorCallsAutoAssignAndSetsAssignedStatus() {
        stubValidOtp();
        when(courseApi.getCourse("CS-BSC")).thenReturn(new CourseApi.CourseDto("CS-BSC", "BSc Computer Science"));
        when(assignmentApi.autoAssign("ENQ-1044", "CS-BSC")).thenReturn(42L);

        EnquiryCreateResponse res = service.createPublicEnquiry(makeRequest(
                EntryPath.NEED_COUNSELLOR, "18_OR_OVER", true, "+94771234567",
                "email-tok", "phone-tok", "CS-BSC", "BSc Computer Science", null));

        assertEquals("ASSIGNED", res.status());
        verify(assignmentApi).autoAssign("ENQ-1044", "CS-BSC");
    }

    @Test
    void ENQ07_under18RequiresGuardianAndNormalizesGuardianPhone() {
        stubValidOtp();
        assertThrows(IllegalArgumentException.class, () -> service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "UNDER_18", true, "+94771234567",
                "email-tok", "phone-tok", "CS-BSC", "CS", null)));

        when(courseApi.getCourse("CS-BSC")).thenReturn(new CourseApi.CourseDto("CS-BSC", "BSc Computer Science"));
        GuardianRequest guardian = new GuardianRequest(
                "Saman Perera", "FATHER", "077 987 6543", "saman@example.com", true, true);

        service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "UNDER_18", true, "+94771234567",
                "email-tok", "phone-tok", "CS-BSC", "CS", guardian));

        ArgumentCaptor<EnquiryGuardian> gCaptor = ArgumentCaptor.forClass(EnquiryGuardian.class);
        verify(guardianRepository).save(gCaptor.capture());
        assertEquals("+94779876543", gCaptor.getValue().getGuardianPhone());
    }

    @Test
    void ENQ08_iitOutageCreatesPendingMatchAndMatchProgrammeResolvesIt() {
        stubValidOtp();
        when(courseApi.getCourse("CS-BSC"))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "IIT down"));

        EnquiryCreateResponse res = service.createPublicEnquiry(makeRequest(
                EntryPath.KNOW_PROCESS, "18_OR_OVER", true, "+94771234567",
                "email-tok", "phone-tok", "CS-BSC", "Computer Science", null));
        assertTrue(res.pendingProgrammeMatch());
        assertEquals("PENDING_PROGRAMME_MATCH", res.status());
        verify(pendingMatchRepository).save(any(PendingProgrammeMatch.class));

        Enquiry stored = new Enquiry("ENQ-1044", EntryPath.KNOW_PROCESS, SourceType.CAMPAIGN,
                "Mr", "Kasun", "Perera", "18_OR_OVER", "kasun@example.com", "+94771234567", "EMAIL", true);
        stored.setStatus("PENDING_PROGRAMME_MATCH");
        when(enquiryRepository.findByRefNo("ENQ-1044")).thenReturn(Optional.of(stored));
        when(pendingMatchRepository.findByEnquiryId(any()))
                .thenReturn(Optional.of(new PendingProgrammeMatch(stored, "Computer Science")));
        doReturn(new CourseApi.CourseDto("CS-BSC", "BSc (Hons) Computer Science"))
                .when(courseApi).getCourse("CS-BSC");

        Enquiry matched = service.matchProgramme(
                "ENQ-1044", new UpdateProgrammeMatchRequest("CS-BSC", "BSc (Hons) Computer Science"), "staff-1");

        assertEquals("CS-BSC", matched.getProgrammeId());
        assertEquals("NEW", matched.getStatus());
        verify(auditApi).log(eq("staff-1"), eq("ENQUIRY_PROGRAMME_MATCHED"), eq("ENQUIRY"),
                eq("ENQ-1044"), anyString());
    }

    @Test
    void RTE09_createStaffEnquirySkipsOtpSavesAndAudits() {
        when(courseApi.getCourse("CS-BSC")).thenReturn(new CourseApi.CourseDto("CS-BSC", "BSc Computer Science"));
        StaffEnquiryCreateRequest req = new StaffEnquiryCreateRequest(
                "Ms", "Nimali", null, "Silva", "18_OR_OVER", SourceType.WALK_IN,
                "0772222222", "nimali@example.com", "Walk-in inquiry",
                "CS-BSC", "BSc Computer Science", "September 2027", 2027,
                "PHONE", EntryPath.KNOW_PROCESS, true, false, null, null, null
        );

        EnquiryCreateResponse res = service.createStaffEnquiry(req, "counsellor1");

        assertEquals("ENQ-1044", res.refNo());
        verify(otpApi, never()).validate(anyString(), anyString());
        verify(duplicateCheckService).flagSharedContacts(any(Enquiry.class));
        verify(auditApi).log(eq("counsellor1"), eq("ENQUIRY_CREATED_STAFF"), eq("ENQUIRY"),
                eq("ENQ-1044"), anyString());
    }
}
