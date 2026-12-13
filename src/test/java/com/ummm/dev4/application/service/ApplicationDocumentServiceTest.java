package com.ummm.dev4.application.service;

import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev4.application.dto.DocumentChecklistItem;
import com.ummm.dev4.application.dto.DocumentChecklistResponse;
import com.ummm.dev4.application.dto.DocumentVerificationRequest;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.entity.ApplicationDocument;
import com.ummm.dev4.application.entity.DocumentVerification;
import com.ummm.dev4.application.repository.ApplicationDocumentRepository;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.dev4.application.repository.DocumentVerificationRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.events.Events;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

// Tests the document checklist, upload, replace and verification rules.
// The database, file storage and other modules are replaced by mocks.
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApplicationDocumentServiceTest {

    @Mock private ApplicationRepository applicationRepository;
    @Mock private ApplicationDocumentRepository documentRepository;
    @Mock private DocumentVerificationRepository verificationRepository;
    @Mock private ApplicationService applicationService;
    @Mock private DocumentFileStorage fileStorage;
    @Mock private AuditApi auditApi;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private ObjectProvider<CourseApi> courseApiProvider;
    @Mock private CourseApi courseApi;

    private ApplicationDocumentService service;
    private Application application;

    // An in-memory stand-in for the application_document table.
    private final List<ApplicationDocument> store = new ArrayList<>();
    private long nextId = 100;

    // The latest saved staff decision (none at the start).
    private DocumentVerification lastVerification;

    @BeforeEach
    void setUp() {
        service = new ApplicationDocumentService(applicationRepository, documentRepository,
                verificationRepository, applicationService, fileStorage, auditApi,
                eventPublisher, courseApiProvider);

        // Application 1 with programme C1.
        application = new Application("ENQ-1");
        ReflectionTestUtils.setField(application, "id", 1L);
        application.setProgramme("C1");
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

        // Saving gives the row an ID, like the real database does.
        when(documentRepository.findByApplicationId(1L)).thenAnswer(i -> new ArrayList<>(store));
        when(documentRepository.save(any(ApplicationDocument.class))).thenAnswer(i -> {
            ApplicationDocument d = i.getArgument(0);
            if (d.getId() == null) {
                ReflectionTestUtils.setField(d, "id", nextId++);
            }
            if (!store.contains(d)) {
                store.add(d);
            }
            return d;
        });
        when(documentRepository.findById(anyLong())).thenAnswer(i -> store.stream()
                .filter(d -> d.getId().equals(i.getArgument(0))).findFirst());
        when(documentRepository.findByApplicationIdAndDocumentCode(eq(1L), anyString()))
                .thenAnswer(i -> store.stream()
                        .filter(d -> d.getDocumentCode().equals(i.getArgument(1))).findFirst());

        // Verification history: remembers the last saved decision.
        when(verificationRepository.findFirstByDocumentIdOrderByVerifiedAtDesc(anyLong()))
                .thenAnswer(i -> Optional.ofNullable(lastVerification));
        when(verificationRepository.save(any(DocumentVerification.class))).thenAnswer(i -> {
            lastVerification = i.getArgument(0);
            return lastVerification;
        });
    }

    // Puts a document that is already in the checklist.
    private ApplicationDocument existingDocument(String code, boolean mandatory) {
        ApplicationDocument d = new ApplicationDocument(1L, code, "Doc " + code, mandatory);
        documentRepository.save(d);
        return d;
    }

    private static int status(ResponseStatusException e) {
        return e.getStatusCode().value();
    }

    // The checklist is created from CourseApi; a repeated code is added only once.
    @Test
    void checklistIsCreatedFromCourseApi() {
        when(courseApiProvider.getIfAvailable()).thenReturn(courseApi);
        when(courseApi.documents("C1")).thenReturn(List.of(
                Map.of("code", "ID", "name", "ID copy", "mandatory", true),
                Map.of("code", "PHOTO", "name", "Photo", "mandatory", false),
                Map.of("code", "ID", "name", "Duplicate", "mandatory", true)));

        DocumentChecklistResponse response = service.checklist(1L, "link", null, false);

        assertEquals(2, response.documents().size());
        assertEquals("NOT_STARTED", response.documentStatus());
        assertTrue(response.documents().get(0).mandatory());
        verify(applicationService).verifyAccess("ENQ-1", "link", null);
    }

    // Until DEV02 has a CourseApi implementation, the checklist is empty (no crash).
    @Test
    void checklistIsEmptyWhenCourseApiIsMissing() {
        when(courseApiProvider.getIfAvailable()).thenReturn(null);

        DocumentChecklistResponse response = service.checklist(1L, "link", null, false);

        assertTrue(response.documents().isEmpty());
        assertEquals("NOT_STARTED", response.documentStatus());
    }

    // Staff read the checklist without any token.
    @Test
    void staffReadChecklistWithoutToken() {
        when(courseApiProvider.getIfAvailable()).thenReturn(null);

        service.checklist(1L, null, null, true);

        verify(applicationService, never()).verifyAccess(anyString(), any(), any());
    }

    // Upload Later is recorded and the application becomes INCOMPLETE.
    @Test
    void uploadLaterMarksDocumentAndStatusIsIncomplete() {
        existingDocument("ID", true);

        DocumentChecklistResponse response =
                service.submitDocument(1L, "ID", null, true, "link", null);

        assertEquals("UPLOAD_LATER", response.documents().get(0).uploadStatus());
        assertEquals("INCOMPLETE", response.documentStatus());
        assertEquals("INCOMPLETE", application.getDocumentStatus());
    }

    // After the only mandatory document is uploaded the status is COMPLETE.
    @Test
    void uploadSavesFileAndCompletesMandatoryDocuments() {
        existingDocument("ID", true);
        MockMultipartFile file = new MockMultipartFile(
                "file", "id.pdf", "application/pdf", "%PDF".getBytes());
        when(fileStorage.store(1L, file)).thenReturn(
                new DocumentFileStorage.Stored("1/abc.pdf", "id.pdf", "application/pdf", 4));

        DocumentChecklistResponse response =
                service.submitDocument(1L, "ID", file, false, "link", null);

        DocumentChecklistItem item = response.documents().get(0);
        assertEquals("UPLOADED", item.uploadStatus());
        assertEquals("PENDING", item.verificationStatus());
        assertEquals("id.pdf", item.fileName());
        assertEquals("COMPLETE", response.documentStatus());
        verify(auditApi).log(eq("APPLICANT"), eq("DOCUMENT_UPLOADED"), eq("APPLICATION"),
                eq("ENQ-1"), anyString());
    }

    // Exactly one of "file" or "uploadLater" is allowed.
    @Test
    void uploadNeedsExactlyOneOfFileOrUploadLater() {
        existingDocument("ID", true);
        MockMultipartFile file = new MockMultipartFile(
                "file", "id.pdf", "application/pdf", "%PDF".getBytes());

        ResponseStatusException both = assertThrows(ResponseStatusException.class,
                () -> service.submitDocument(1L, "ID", file, true, "link", null));
        ResponseStatusException neither = assertThrows(ResponseStatusException.class,
                () -> service.submitDocument(1L, "ID", null, false, "link", null));

        assertEquals(400, status(both));
        assertEquals(400, status(neither));
    }

    // A document that is not on the checklist gives 404.
    @Test
    void unknownDocumentCodeIs404() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.submitDocument(1L, "NOPE", null, true, "link", null));

        assertEquals(404, status(ex));
    }

    // An unknown application looks like an invalid token (401), so IDs cannot be probed.
    @Test
    void unknownApplicationLooksLikeInvalidToken() {
        when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.submitDocument(99L, "ID", null, true, "link", null));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), status(ex));
    }

    // Once staff verified a document, it cannot be replaced.
    @Test
    void verifiedDocumentCannotBeReplaced() {
        ApplicationDocument d = existingDocument("ID", true);
        d.markUploaded("id.pdf", "application/pdf", 4, "1/abc.pdf");
        lastVerification = new DocumentVerification(d.getId(), "VERIFIED", null, "staff1");
        MockMultipartFile file = new MockMultipartFile(
                "file", "new.pdf", "application/pdf", "%PDF".getBytes());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.replaceDocument(d.getId(), file, "link", null));

        assertEquals(409, status(ex));
        verify(fileStorage, never()).store(anyLong(), any());
    }

    // Replacing saves the new file and deletes the old one from disk.
    @Test
    void replaceStoresNewFileAndDeletesOldOne() {
        ApplicationDocument d = existingDocument("ID", true);
        d.markUploaded("id.pdf", "application/pdf", 4, "1/old.pdf");
        MockMultipartFile file = new MockMultipartFile(
                "file", "new.pdf", "application/pdf", "%PDF".getBytes());
        when(fileStorage.store(1L, file)).thenReturn(
                new DocumentFileStorage.Stored("1/new.pdf", "new.pdf", "application/pdf", 4));

        DocumentChecklistResponse response = service.replaceDocument(d.getId(), file, "link", null);

        assertEquals("new.pdf", response.documents().get(0).fileName());
        verify(fileStorage).deleteQuietly("1/old.pdf");
    }

    // UNCLEAR publishes DocumentRejected and the application is INCOMPLETE again.
    @Test
    void unclearPublishesEventAndKeepsApplicationIncomplete() {
        ApplicationDocument d = existingDocument("ID", true);
        d.markUploaded("id.pdf", "application/pdf", 4, "1/abc.pdf");

        DocumentChecklistItem item = service.verifyDocument(
                d.getId(), new DocumentVerificationRequest("unclear", " Blurry scan "), "staff1");

        assertEquals("UNCLEAR", item.verificationStatus());
        assertEquals("Blurry scan", item.verificationRemarks());
        assertEquals("INCOMPLETE", application.getDocumentStatus());
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        Events.DocumentRejected rejected = assertInstanceOf(Events.DocumentRejected.class, event.getValue());
        assertEquals("ENQ-1", rejected.refNo());
        assertEquals(d.getId(), rejected.documentId());
        assertEquals("Blurry scan", rejected.remarks());
    }

    // VERIFIED saves the decision but publishes no event.
    @Test
    void verifiedDoesNotPublishEvent() {
        ApplicationDocument d = existingDocument("ID", true);
        d.markUploaded("id.pdf", "application/pdf", 4, "1/abc.pdf");

        service.verifyDocument(d.getId(), new DocumentVerificationRequest("VERIFIED", null), "staff1");

        verify(eventPublisher, never()).publishEvent(any(Object.class));
        verify(verificationRepository).save(any(DocumentVerification.class));
    }

    // UNCLEAR without remarks gives 400.
    @Test
    void unclearNeedsRemarks() {
        ApplicationDocument d = existingDocument("ID", true);
        d.markUploaded("id.pdf", "application/pdf", 4, "1/abc.pdf");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyDocument(
                        d.getId(), new DocumentVerificationRequest("UNCLEAR", "  "), "staff1"));

        assertEquals(400, status(ex));
    }

    // A document that was never uploaded cannot be verified (409).
    @Test
    void onlyUploadedDocumentCanBeVerified() {
        ApplicationDocument d = existingDocument("ID", true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyDocument(
                        d.getId(), new DocumentVerificationRequest("VERIFIED", null), "staff1"));

        assertEquals(409, status(ex));
    }

    // Any status other than VERIFIED or UNCLEAR gives 400.
    @Test
    void badStatusIs400() {
        ApplicationDocument d = existingDocument("ID", true);
        d.markUploaded("id.pdf", "application/pdf", 4, "1/abc.pdf");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyDocument(
                        d.getId(), new DocumentVerificationRequest("MAYBE", null), "staff1"));

        assertEquals(400, status(ex));
    }
}