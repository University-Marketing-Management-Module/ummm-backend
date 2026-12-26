package com.ummm.dev2.enquiry.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tracks enquiries submitted when the programme could not be picked from the live IIT catalogue.
 * Matches V203__enquiry_tables.sql exactly for ddl-auto: validate.
 * Callers: PendingProgrammeMatchRepository, EnquiryService. FR-ENQ-08.
 */
@Entity
@Table(name = "pending_programme_match")
public class PendingProgrammeMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enquiry_id", nullable = false, unique = true)
    private Enquiry enquiry;

    @Column(name = "entered_programme", length = 255)
    private String enteredProgramme;

    @Column(name = "matched_programme_id", length = 100)
    private String matchedProgrammeId;

    @Column(name = "matched_at")
    private Instant matchedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Required by JPA. */
    protected PendingProgrammeMatch() {
    }

    /**
     * Creates a pending programme match entry for an enquiry without a selected live programme.
     * Callers: EnquiryService, unit tests. FR-ENQ-08.
     */
    public PendingProgrammeMatch(Enquiry enquiry, String enteredProgramme) {
        this.enquiry = enquiry;
        this.enteredProgramme = enteredProgramme;
    }

    /**
     * Marks this pending match as resolved with a validated IIT programme ID.
     * Callers: EnquiryService. FR-ENQ-08.
     */
    public void markMatched(String programmeId) {
        this.matchedProgrammeId = programmeId;
        this.matchedAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    /** Returns the database ID. Callers: services/repositories. FR-ENQ-08. */
    public Long getId() { return id; }

    /** Returns the owning Enquiry. Callers: EnquiryService. FR-ENQ-08. */
    public Enquiry getEnquiry() { return enquiry; }

    /** Returns the free-text or blank programme entered by the applicant. Callers: staff match UI/service. FR-ENQ-08. */
    public String getEnteredProgramme() { return enteredProgramme; }

    /** Returns the matched IIT programme ID once resolved. Callers: EnquiryService. FR-ENQ-08. */
    public String getMatchedProgrammeId() { return matchedProgrammeId; }

    /** Returns when the programme was matched. Callers: EnquiryService. FR-ENQ-08. */
    public Instant getMatchedAt() { return matchedAt; }

    /** Returns creation timestamp. Callers: retention/audit. FR-ENQ-08. */
    public Instant getCreatedAt() { return createdAt; }
}
