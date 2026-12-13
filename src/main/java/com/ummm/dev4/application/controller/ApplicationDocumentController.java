package com.ummm.dev4.application.controller;

import com.ummm.dev4.application.dto.DocumentChecklistItem;
import com.ummm.dev4.application.dto.DocumentChecklistResponse;
import com.ummm.dev4.application.dto.DocumentVerificationRequest;
import com.ummm.dev4.application.service.ApplicationDocumentService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

// Document checklist, upload and verification endpoints.
@RestController
@RequestMapping("/api/v1")
public class ApplicationDocumentController {

    private final ApplicationDocumentService documentService;

    public ApplicationDocumentController(ApplicationDocumentService documentService) {
        this.documentService = documentService;
    }

    // Checklist with statuses (applicant with a token, or staff).
    @GetMapping("/applications/{id}/documents")
    public DocumentChecklistResponse checklist(
            @PathVariable Long id,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken,
            Authentication authentication) {
        return documentService.checklist(id, linkToken, otpToken, isStaff(authentication));
    }

    // Uploads a file, or marks the document Upload Later (multipart).
    @PostMapping(value = "/applications/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentChecklistResponse upload(
            @PathVariable Long id,
            @RequestParam("documentCode") String documentCode,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "uploadLater", defaultValue = "false") boolean uploadLater,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken) {
        return documentService.submitDocument(id, documentCode, file, uploadLater, linkToken, otpToken);
    }

    // Replaces an uploaded file (multipart).
    @PutMapping(value = "/documents/{docId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentChecklistResponse replace(
            @PathVariable Long docId,
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken) {
        return documentService.replaceDocument(docId, file, linkToken, otpToken);
    }

    // Staff decision: VERIFIED or UNCLEAR (UNCLEAR publishes DocumentRejected).
    @PatchMapping("/documents/{docId}/verification")
    @RequirePermission(Permissions.DOCUMENT_VERIFY)
    public DocumentChecklistItem verify(
            @PathVariable Long docId,
            @Valid @RequestBody DocumentVerificationRequest request,
            Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return documentService.verifyDocument(docId, request, authentication.getName());
    }

    // Downloads the stored file so staff can check it.
    @GetMapping("/documents/{docId}/file")
    public ResponseEntity<org.springframework.core.io.Resource> file(
            @PathVariable Long docId,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken,
            Authentication authentication) {
        ApplicationDocumentService.DocumentFile file =
                documentService.downloadFile(docId, linkToken, otpToken, isStaff(authentication));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(file.resource());
    }

    // Staff who may see documents: APPLICATION_REVIEW or DOCUMENT_VERIFY (JWT PERM_...).
    private static boolean isStaff(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream().anyMatch(a ->
                ("PERM_" + Permissions.APPLICATION_REVIEW).equals(a.getAuthority())
                        || ("PERM_" + Permissions.DOCUMENT_VERIFY).equals(a.getAuthority()));
    }
}