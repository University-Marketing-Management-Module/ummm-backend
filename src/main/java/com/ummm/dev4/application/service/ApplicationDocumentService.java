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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Document checklist, upload, Upload Later, replacement and staff verification
// (FR-APP-07 to 10, 16, 17, 19).
@Service
public class ApplicationDocumentService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationDocumentService.class);

    // Keys of one entry returned by CourseApi.documents(). TODO: confirm these names with DEV02.
    static final String KEY_CODE = "code";
    static final String KEY_NAME = "name";
    static final String KEY_MANDATORY = "mandatory";

    private final ApplicationRepository applicationRepository;
    private final ApplicationDocumentRepository documentRepository;
    private final DocumentVerificationRepository verificationRepository;
    private final ApplicationService applicationService;
    private final DocumentFileStorage fileStorage;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectProvider<CourseApi> courseApiProvider;

    public ApplicationDocumentService(ApplicationRepository applicationRepository,
                                      ApplicationDocumentRepository documentRepository,
                                      DocumentVerificationRepository verificationRepository,
                                      ApplicationService applicationService,
                                      DocumentFileStorage fileStorage,
                                      AuditApi auditApi,
                                      ApplicationEventPublisher eventPublisher,
                                      ObjectProvider<CourseApi> courseApiProvider) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.verificationRepository = verificationRepository;
        this.applicationService = applicationService;
        this.fileStorage = fileStorage;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
        this.courseApiProvider = courseApiProvider;
    }

    // A file ready to send to the browser.
    public record DocumentFile(Resource resource, String fileName, String contentType) {
    }

    // ---------------------------------------------------------------- checklist

    // Reads the checklist. Staff need no token; everyone else needs one.
    @Transactional
    public DocumentChecklistResponse checklist(
            Long applicationId, String linkToken, String otpToken, boolean staff) {

        Application application = staff
                ? applicationForStaff(applicationId)
                : applicationForApplicant(applicationId, linkToken, otpToken);

        syncChecklist(application);
        return toResponse(application, refreshDocumentStatus(application));
    }

    // ------------------------------------------------------------------ upload

    // Uploads a file, or marks the document Upload Later (FR-APP-09).
    @Transactional
    public DocumentChecklistResponse submitDocument(
            Long applicationId, String documentCode, MultipartFile file, boolean uploadLater,
            String linkToken, String otpToken) {

        Application application = applicationForApplicant(applicationId, linkToken, otpToken);

        boolean hasFile = file != null && !file.isEmpty();
        if (hasFile == uploadLater) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Send either a file or uploadLater=true, not both and not neither.");
        }
        if (documentCode == null || documentCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "documentCode is required.");
        }

        syncChecklist(application);
        ApplicationDocument document = documentRepository
                .findByApplicationIdAndDocumentCode(application.getId(), documentCode.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "This document is not required for the application."));

        if (uploadLater) {
            if ("UPLOADED".equals(document.getUploadStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This document is already uploaded. Use replace to change it.");
            }
            document.markUploadLater();
            documentRepository.save(document);
            auditApi.log("APPLICANT", "DOCUMENT_UPLOAD_LATER", "APPLICATION",
                    application.getRefNo(), "Upload later: " + document.getDocumentCode());
        } else {
            if ("UPLOADED".equals(document.getUploadStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This document is already uploaded. Use replace to change it.");
            }
            saveFile(application, document, file, "DOCUMENT_UPLOADED");
        }

        return toResponse(application, refreshDocumentStatus(application));
    }

    // Replaces an uploaded file (FR-APP-10). A verified document cannot be replaced.
    @Transactional
    public DocumentChecklistResponse replaceDocument(
            Long documentId, MultipartFile file, String linkToken, String otpToken) {

        ApplicationDocument document = documentRepository.findById(documentId)
                .orElseThrow(ApplicationDocumentService::invalidToken);
        Application application = applicationForApplicant(
                document.getApplicationId(), linkToken, otpToken);

        if (!"UPLOADED".equals(document.getUploadStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nothing to replace. Upload the document first.");
        }
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose a file to upload.");
        }
        Optional<DocumentVerification> current = currentVerification(document);
        if (current.isPresent() && "VERIFIED".equals(current.get().getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This document is already verified and cannot be replaced.");
        }

        saveFile(application, document, file, "DOCUMENT_REPLACED");
        return toResponse(application, refreshDocumentStatus(application));
    }

    // ------------------------------------------------------------ verification

    // Staff mark an uploaded document VERIFIED or UNCLEAR (FR-APP-16, 17).
    @Transactional
    public DocumentChecklistItem verifyDocument(
            Long documentId, DocumentVerificationRequest request, String verifiedBy) {

        ApplicationDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found."));
        if (!"UPLOADED".equals(document.getUploadStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only an uploaded document can be verified.");
        }

        String status = request.status() == null ? "" : request.status().trim().toUpperCase();
        if (!status.equals("VERIFIED") && !status.equals("UNCLEAR")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "status must be VERIFIED or UNCLEAR.");
        }
        String remarks = clean(request.remarks());
        if (status.equals("UNCLEAR") && remarks == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Remarks are required when a document is unclear.");
        }

        Application application = applicationRepository.findById(document.getApplicationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));

        verificationRepository.save(new DocumentVerification(document.getId(), status, remarks, verifiedBy));
        refreshDocumentStatus(application);

        auditApi.log(verifiedBy, "DOCUMENT_" + status, "APPLICATION", application.getRefNo(),
                "Document " + document.getDocumentCode() + " marked " + status);

        // DEV03 tells the applicant to upload a clearer copy.
        if (status.equals("UNCLEAR")) {
            eventPublisher.publishEvent(new Events.DocumentRejected(
                    application.getId(), application.getRefNo(), document.getId(), remarks));
        }

        return toItem(document, currentVerification(document));
    }

    // -------------------------------------------------------------------- file

    // Gives the saved file to staff or to the applicant who owns it.
    @Transactional(readOnly = true)
    public DocumentFile downloadFile(Long documentId, String linkToken, String otpToken, boolean staff) {
        ApplicationDocument document;
        if (staff) {
            document = documentRepository.findById(documentId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found."));
        } else {
            document = documentRepository.findById(documentId)
                    .orElseThrow(ApplicationDocumentService::invalidToken);
            applicationForApplicant(document.getApplicationId(), linkToken, otpToken);
        }

        if (!"UPLOADED".equals(document.getUploadStatus()) || document.getStoragePath() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No file has been uploaded.");
        }
        return new DocumentFile(fileStorage.load(document.getStoragePath()),
                document.getFileName(), document.getContentType());
    }

    // ----------------------------------------------------------------- helpers

    // Saves the new file, then removes the old one.
    private void saveFile(Application application, ApplicationDocument document,
                          MultipartFile file, String auditAction) {
        String oldPath = document.getStoragePath();
        DocumentFileStorage.Stored stored = fileStorage.store(application.getId(), file);
        try {
            document.markUploaded(stored.originalName(), stored.contentType(),
                    stored.size(), stored.path());
            documentRepository.save(document);
        } catch (RuntimeException e) {
            fileStorage.deleteQuietly(stored.path());
            throw e;
        }
        if (oldPath != null) {
            fileStorage.deleteQuietly(oldPath);
        }
        auditApi.log("APPLICANT", auditAction, "APPLICATION", application.getRefNo(),
                document.getDocumentCode() + ": " + stored.originalName());
    }

    // Adds a row for every required document that is not in the checklist yet.
    // Rows are never removed, so earlier uploads are kept.
    private void syncChecklist(Application application) {
        Set<String> codes = new HashSet<>();
        for (ApplicationDocument d : documentRepository.findByApplicationId(application.getId())) {
            codes.add(d.getDocumentCode());
        }
        for (ApplicationDocument required : requirements(application)) {
            if (codes.add(required.getDocumentCode())) {
                documentRepository.save(required);
            }
        }
    }

    // Required documents of the chosen programme, from DEV02's CourseApi.
    // Empty when CourseApi has no implementation yet, no programme is chosen, or it fails.
    private List<ApplicationDocument> requirements(Application application) {
        CourseApi courseApi = courseApiProvider.getIfAvailable();
        String programme = application.getProgramme();
        if (courseApi == null || programme == null || programme.isBlank()) {
            return List.of();
        }

        List<Map<String, Object>> raw;
        try {
            raw = courseApi.documents(programme.trim());
        } catch (RuntimeException e) {
            log.warn("Could not read document requirements for {}: {}", programme, e.getMessage());
            return List.of();
        }
        if (raw == null) {
            return List.of();
        }

        List<ApplicationDocument> result = new ArrayList<>();
        for (Map<String, Object> entry : raw) {
            String code = text(entry.get(KEY_CODE));
            String name = text(entry.get(KEY_NAME));
            if (code == null || name == null) {
                continue;
            }
            boolean mandatory = Boolean.parseBoolean(String.valueOf(entry.get(KEY_MANDATORY)));
            result.add(new ApplicationDocument(application.getId(), code, name, mandatory));
        }
        return result;
    }

    // NOT_STARTED, INCOMPLETE (mandatory documents outstanding) or COMPLETE (FR-APP-19).
    // A mandatory document is outstanding if it is not uploaded or staff marked it unclear.
    private String refreshDocumentStatus(Application application) {
        List<ApplicationDocument> documents = documentRepository.findByApplicationId(application.getId());

        String status;
        if (documents.isEmpty()) {
            status = "NOT_STARTED";
        } else {
            boolean outstanding = documents.stream().anyMatch(d -> d.isMandatory()
                    && (!"UPLOADED".equals(d.getUploadStatus()) || isUnclear(d)));
            boolean anyProgress = documents.stream()
                    .anyMatch(d -> !"NOT_UPLOADED".equals(d.getUploadStatus()));
            status = !outstanding ? "COMPLETE" : anyProgress ? "INCOMPLETE" : "NOT_STARTED";
        }

        if (!status.equals(application.getDocumentStatus())) {
            application.setDocumentStatus(status);
            applicationRepository.save(application);
        }
        return status;
    }

    private boolean isUnclear(ApplicationDocument document) {
        return currentVerification(document)
                .map(v -> "UNCLEAR".equals(v.getStatus())).orElse(false);
    }

    // The latest staff decision, only if it was made on the file that is stored now.
    private Optional<DocumentVerification> currentVerification(ApplicationDocument document) {
        return verificationRepository.findFirstByDocumentIdOrderByVerifiedAtDesc(document.getId())
                .filter(v -> document.getUploadedAt() == null
                        || !v.getVerifiedAt().isBefore(document.getUploadedAt()));
    }

    private DocumentChecklistResponse toResponse(Application application, String documentStatus) {
        List<DocumentChecklistItem> items = documentRepository.findByApplicationId(application.getId())
                .stream()
                .sorted(Comparator.comparing(ApplicationDocument::getId))
                .map(d -> toItem(d, currentVerification(d)))
                .toList();
        return new DocumentChecklistResponse(
                application.getId(), application.getRefNo(), documentStatus, items);
    }

    private static DocumentChecklistItem toItem(
            ApplicationDocument d, Optional<DocumentVerification> verification) {
        String verificationStatus = null;
        String remarks = null;
        if ("UPLOADED".equals(d.getUploadStatus())) {
            verificationStatus = verification.map(DocumentVerification::getStatus).orElse("PENDING");
            remarks = verification.map(DocumentVerification::getRemarks).orElse(null);
        }
        return new DocumentChecklistItem(d.getId(), d.getDocumentCode(), d.getDocumentName(),
                d.isMandatory(), d.getUploadStatus(), d.getFileName(), d.getFileSize(),
                d.getUploadedAt(), verificationStatus, remarks);
    }

    // Staff get a 404 for an unknown ID.
    private Application applicationForStaff(Long applicationId) {
        return applicationRepository.findById(applicationId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
    }

    // An unknown ID looks the same as an invalid token, so IDs cannot be probed.
    private Application applicationForApplicant(Long applicationId, String linkToken, String otpToken) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(ApplicationDocumentService::invalidToken);
        applicationService.verifyAccess(application.getRefNo(), linkToken, otpToken);
        return application;
    }

    private static ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired token.");
    }

    private static String text(Object value) {
        if (value == null) {
            return null;
        }
        String s = String.valueOf(value).trim();
        return s.isEmpty() ? null : s;
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}