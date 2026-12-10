
package com.ummm.dev4.application.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Represents an application owned and managed by DEV 04.
@Entity
@Table(name = "application")
public class Application {

    // Unique database ID generated automatically.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Connects this application to the original enquiry.
    // This is a reference number, not a cross-module foreign key.
    @Column(name = "ref_no", nullable = false, unique = true)
    private String refNo;

    // Records the current application status.
    @Column(name = "status", nullable = false)
    private String status;

    // Records the current document verification status.
    @Column(name = "document_status", nullable = false)
    private String documentStatus;

    // Records when the application was created.
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "address")
    private String address;

    @Column(name = "country")
    private String country;

    @Column(name = "branch")
    private String branch;

    @Column(name = "programme")
    private String programme;

    @Column(name = "intake")
    private String intake;

    @Column(name = "study_mode")
    private String studyMode;

    // When the applicant submitted the application.
    @Column(name = "submitted_at")
    private Instant submittedAt;

    // The applicant accepted the privacy notice (FR-APP-11).
    @Column(name = "privacy_notice_accepted", nullable = false)
    private boolean privacyNoticeAccepted;

    // Guardian consent recorded for under-18 applicants (FR-APP-13).
    @Column(name = "guardian_consent", nullable = false)
    private boolean guardianConsent;

    // True once an offer is issued; the details can no longer be edited (FR-APP-12).
    @Column(name = "details_locked", nullable = false)
    private boolean detailsLocked;

    // Records when the application was last updated.
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Required by JPA when loading an application from the database.
    protected Application() {
    }
    // Creates a new draft application linked to an enquiry.
    public Application(String refNo) {
        this.refNo = refNo;
        this.status = "DRAFT";
        this.documentStatus = "NOT_STARTED";
    }

    // Lists the required personal and course details that are still empty.
    public List<String> missingDetails() {
        List<String> missing = new ArrayList<>();
        if (isBlank(address)) missing.add("address");
        if (isBlank(country)) missing.add("country");
        if (isBlank(branch)) missing.add("branch");
        if (isBlank(programme)) missing.add("programme");
        if (isBlank(intake)) missing.add("intake");
        if (isBlank(studyMode)) missing.add("study mode");
        return missing;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Marks the application as submitted.
    public void submit(boolean privacyNoticeAccepted, boolean guardianConsent) {
        this.status = "SUBMITTED";
        this.privacyNoticeAccepted = privacyNoticeAccepted;
        this.guardianConsent = guardianConsent;
        this.submittedAt = Instant.now();
    }

    // Locks the details after an offer is issued.
    public void lockDetails() {
        this.detailsLocked = true;
    }


    // Set timestamps automatically before the first database save.
    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    // Update the modification timestamp before database updates.
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    // Returns the database ID.
    public Long getId() {
        return id;
    }

    // Returns the linked enquiry reference.
    public String getRefNo() {
        return refNo;
    }

    // Sets the linked enquiry reference.
    public void setRefNo(String refNo) {
        this.refNo = refNo;
    }

    // Returns the application status.
    public String getStatus() {
        return status;
    }

    // Updates the application status.
    public void setStatus(String status) {
        this.status = status;
    }

    // Returns the document verification status.
    public String getDocumentStatus() {
        return documentStatus;
    }

    // Updates the document verification status.
    public void setDocumentStatus(String documentStatus) {
        this.documentStatus = documentStatus;
    }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }

    public String getProgramme() { return programme; }
    public void setProgramme(String programme) { this.programme = programme; }

    public String getIntake() { return intake; }
    public void setIntake(String intake) { this.intake = intake; }

    public String getStudyMode() { return studyMode; }
    public void setStudyMode(String studyMode) { this.studyMode = studyMode; }

    public Instant getSubmittedAt() { return submittedAt; }
    public boolean isPrivacyNoticeAccepted() { return privacyNoticeAccepted; }
    public boolean isGuardianConsent() { return guardianConsent; }

    // Returns the application creation time.
    public Instant getCreatedAt() {
        return createdAt;
    }

    // Returns the latest modification time.
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public boolean isDetailsLocked() { return detailsLocked; }
}
