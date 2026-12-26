package com.ummm.dev2.enquiry.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Guardian details and consent attached to an UNDER_18 or parent-submitted {@link Enquiry}.
 * Matches V203__enquiry_tables.sql exactly for ddl-auto: validate.
 * Callers: EnquiryGuardianRepository, EnquiryService, EnquiryApiImpl. FR-ENQ-07.
 */
@Entity
@Table(name = "enquiry_guardian")
public class EnquiryGuardian {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enquiry_id", nullable = false, unique = true)
    private Enquiry enquiry;

    @Column(name = "guardian_name", nullable = false, length = 200)
    private String guardianName;

    @Column(name = "relationship", nullable = false, length = 30)
    private String relationship;

    @Column(name = "guardian_phone", nullable = false, length = 30)
    private String guardianPhone;

    @Column(name = "guardian_email", length = 254)
    private String guardianEmail;

    @Column(name = "guardian_consent", nullable = false)
    private boolean guardianConsent;

    @Column(name = "submitted_by_parent", nullable = false)
    private boolean submittedByParent;

    /** Required by JPA. */
    protected EnquiryGuardian() {
    }

    /**
     * Constructs a guardian record linked to an existing {@link Enquiry}.
     * Callers: EnquiryService, unit tests. FR-ENQ-07.
     */
    public EnquiryGuardian(Enquiry enquiry, String guardianName, String relationship,
                           String guardianPhone, String guardianEmail,
                           boolean guardianConsent, boolean submittedByParent) {
        this.enquiry = enquiry;
        this.guardianName = guardianName;
        this.relationship = relationship;
        this.guardianPhone = guardianPhone;
        this.guardianEmail = guardianEmail;
        this.guardianConsent = guardianConsent;
        this.submittedByParent = submittedByParent;
    }

    /** Returns the database ID. Callers: services/repositories. FR-ENQ-07. */
    public Long getId() { return id; }

    /** Returns the owning Enquiry. Callers: EnquiryService. FR-ENQ-07. */
    public Enquiry getEnquiry() { return enquiry; }

    /** Returns the guardian's full name. Callers: EnquiryApiImpl. FR-ENQ-07. */
    public String getGuardianName() { return guardianName; }

    /** Sets the guardian's full name. Callers: EnquiryService. FR-ENQ-07. */
    public void setGuardianName(String guardianName) { this.guardianName = guardianName; }

    /** Returns the guardian relationship (e.g. MOTHER, FATHER, LEGAL_GUARDIAN). Callers: EnquiryService. FR-ENQ-07. */
    public String getRelationship() { return relationship; }

    /** Sets the guardian relationship. Callers: EnquiryService. FR-ENQ-07. */
    public void setRelationship(String relationship) { this.relationship = relationship; }

    /** Returns the guardian phone number. Callers: EnquiryApiImpl. FR-ENQ-07. */
    public String getGuardianPhone() { return guardianPhone; }

    /** Sets the guardian phone number. Callers: EnquiryService. FR-ENQ-07. */
    public void setGuardianPhone(String guardianPhone) { this.guardianPhone = guardianPhone; }

    /** Returns the optional guardian email. Callers: EnquiryApiImpl. FR-ENQ-07. */
    public String getGuardianEmail() { return guardianEmail; }

    /** Sets the optional guardian email. Callers: EnquiryService. FR-ENQ-07. */
    public void setGuardianEmail(String guardianEmail) { this.guardianEmail = guardianEmail; }

    /** Returns whether guardian consent was granted. Callers: EnquiryApiImpl, Dev1 RecipientApi. FR-ENQ-07. */
    public boolean isGuardianConsent() { return guardianConsent; }

    /** Sets guardian consent. Callers: EnquiryService. FR-ENQ-07. */
    public void setGuardianConsent(boolean guardianConsent) { this.guardianConsent = guardianConsent; }

    /** Returns whether the enquiry was submitted by a parent/guardian. Callers: EnquiryService. FR-ENQ-07. */
    public boolean isSubmittedByParent() { return submittedByParent; }

    /** Sets parent-submitted flag. Callers: EnquiryService. FR-ENQ-07. */
    public void setSubmittedByParent(boolean submittedByParent) { this.submittedByParent = submittedByParent; }
}
