package com.ummm.dev4.application.entity;

import jakarta.persistence.*;
import java.time.Instant;

// One required document of an application.
@Entity
@Table(name = "application_document")
public class ApplicationDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Plain ID column, not a JPA relationship.
    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    // Requirement code from the course data.
    @Column(name = "document_code", nullable = false)
    private String documentCode;

    @Column(name = "document_name", nullable = false)
    private String documentName;

    @Column(name = "mandatory", nullable = false)
    private boolean mandatory;

    // NOT_UPLOADED, UPLOAD_LATER or UPLOADED.
    @Column(name = "upload_status", nullable = false)
    private String uploadStatus;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "storage_path")
    private String storagePath;

    @Column(name = "uploaded_at")
    private Instant uploadedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Required by JPA.
    protected ApplicationDocument() {
    }

    // Creates a required document that has not been uploaded yet.
    public ApplicationDocument(Long applicationId, String documentCode,
                               String documentName, boolean mandatory) {
        this.applicationId = applicationId;
        this.documentCode = documentCode;
        this.documentName = documentName;
        this.mandatory = mandatory;
        this.uploadStatus = "NOT_UPLOADED";
    }

    // The applicant chose to upload this document later.
    public void markUploadLater() {
        this.uploadStatus = "UPLOAD_LATER";
    }

    // Records an uploaded (or replaced) file.
    public void markUploaded(String fileName, String contentType,
                             long fileSize, String storagePath) {
        this.uploadStatus = "UPLOADED";
        this.fileName = fileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.storagePath = storagePath;
        this.uploadedAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public String getDocumentCode() { return documentCode; }
    public String getDocumentName() { return documentName; }
    public boolean isMandatory() { return mandatory; }
    public String getUploadStatus() { return uploadStatus; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public Long getFileSize() { return fileSize; }
    public String getStoragePath() { return storagePath; }
    public Instant getUploadedAt() { return uploadedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}