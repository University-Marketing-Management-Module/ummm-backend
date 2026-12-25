package com.ummm.dev2.enquiry.entity;

import com.ummm.shared.enums.EntryPath;
import com.ummm.shared.enums.SourceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Core enquiry entity owned by Dev2 (matches V203__enquiry_tables.sql exactly for ddl-auto: validate).
 * Purpose: persists prospective student enquiries without storing restricted identity/academic fields.
 * Links to other modules use plain columns (refNo, eventId) with no cross-module foreign keys.
 * Callers: EnquiryRepository, EnquiryService, DuplicateCheckService, EnquiryApiImpl. FR-ENQ-01 to FR-ENQ-09.
 */
@Entity
@Table(name = "enquiry")
public class Enquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ref_no", nullable = false, unique = true, length = 20)
    private String refNo;

    @Column(name = "status", nullable = false, length = 40)
    private String status = "NEW";

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_path", nullable = false, length = 20)
    private EntryPath entryPath;

    @Column(name = "title", nullable = false, length = 10)
    private String title;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "middle_name", length = 100)
    private String middleName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "age_group", nullable = false, length = 20)
    private String ageGroup;

    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Column(name = "phone", nullable = false, length = 30)
    private String phone;

    @Column(name = "preferred_contact_method", nullable = false, length = 10)
    private String preferredContactMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 30)
    private SourceType source;

    @Column(name = "programme_id", length = 100)
    private String programmeId;

    @Column(name = "programme", length = 255)
    private String programme;

    @Column(name = "intake", length = 100)
    private String intake;

    @Column(name = "intake_year")
    private Integer intakeYear;

    @Column(name = "help_message", length = 2000)
    private String helpMessage;

    @Column(name = "campaign_id", length = 100)
    private String campaignId;

    @Column(name = "event_id")
    private Long eventId;

    @Column(name = "duplicate_of_ref_no", length = 20)
    private String duplicateOfRefNo;

    @Column(name = "contact_consent", nullable = false)
    private boolean contactConsent;

    @Column(name = "marketing_consent", nullable = false)
    private boolean marketingConsent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Required by JPA. */
    protected Enquiry() {
    }

    /**
     * Constructs a new Enquiry with required core fields.
     * Callers: EnquiryService, EnquiryApiImpl, unit tests. FR-ENQ-01, FR-ENQ-06.
     */
    public Enquiry(String refNo, EntryPath entryPath, SourceType source, String title,
                   String firstName, String lastName, String ageGroup,
                   String email, String phone, String preferredContactMethod, boolean contactConsent) {
        this.refNo = refNo;
        this.entryPath = entryPath;
        this.source = source;
        this.title = title;
        this.firstName = firstName;
        this.lastName = lastName;
        this.ageGroup = ageGroup;
        this.email = email;
        this.phone = phone;
        this.preferredContactMethod = preferredContactMethod;
        this.contactConsent = contactConsent;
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

    /** Returns the database ID. Callers: EnquiryGuardian, PendingProgrammeMatch, services. FR-ENQ-01. */
    public Long getId() { return id; }

    /** Returns the unique enquiry reference number. Callers: all enquiry services and APIs. FR-ENQ-05. */
    public String getRefNo() { return refNo; }

    /** Sets the unique enquiry reference number. Callers: EnquiryService. FR-ENQ-05. */
    public void setRefNo(String refNo) { this.refNo = refNo; }

    /** Returns the current enquiry status. Callers: EnquiryApiImpl, services. FR-ENQ-09. */
    public String getStatus() { return status; }

    /** Updates the enquiry status. Callers: EnquiryService, EnquiryApiImpl. FR-ENQ-09. */
    public void setStatus(String status) { this.status = status; }

    /** Returns the chosen entry path. Callers: EnquiryService, EnquiryApiImpl. FR-PORT-03, FR-ENQ-06. */
    public EntryPath getEntryPath() { return entryPath; }

    /** Sets the chosen entry path. Callers: EnquiryService. FR-PORT-03, FR-ENQ-06. */
    public void setEntryPath(EntryPath entryPath) { this.entryPath = entryPath; }

    /** Returns the enquirer title. Callers: EnquiryApiImpl, DuplicateCheckService. FR-ENQ-01. */
    public String getTitle() { return title; }

    /** Sets the enquirer title. Callers: EnquiryService. FR-ENQ-01. */
    public void setTitle(String title) { this.title = title; }

    /** Returns the first name. Callers: EnquiryApiImpl, DuplicateCheckService. FR-ENQ-01. */
    public String getFirstName() { return firstName; }

    /** Sets the first name. Callers: EnquiryService. FR-ENQ-01. */
    public void setFirstName(String firstName) { this.firstName = firstName; }

    /** Returns the optional middle name. Callers: EnquiryApiImpl. FR-ENQ-01. */
    public String getMiddleName() { return middleName; }

    /** Sets the optional middle name. Callers: EnquiryService. FR-ENQ-01. */
    public void setMiddleName(String middleName) { this.middleName = middleName; }

    /** Returns the last name. Callers: EnquiryApiImpl, DuplicateCheckService. FR-ENQ-01. */
    public String getLastName() { return lastName; }

    /** Sets the last name. Callers: EnquiryService. FR-ENQ-01. */
    public void setLastName(String lastName) { this.lastName = lastName; }

    /** Returns the age group (18_OR_OVER or UNDER_18). Callers: EnquiryService, EnquiryApiImpl. FR-ENQ-01, FR-ENQ-07. */
    public String getAgeGroup() { return ageGroup; }

    /** Sets the age group (18_OR_OVER or UNDER_18). Callers: EnquiryService. FR-ENQ-01, FR-ENQ-07. */
    public void setAgeGroup(String ageGroup) { this.ageGroup = ageGroup; }

    /** Returns the enquirer email address. Callers: DuplicateCheckService, EnquiryApiImpl. FR-ENQ-01, FR-ENQ-02. */
    public String getEmail() { return email; }

    /** Sets the enquirer email address. Callers: EnquiryService. FR-ENQ-01. */
    public void setEmail(String email) { this.email = email; }

    /** Returns the enquirer phone number. Callers: DuplicateCheckService, EnquiryApiImpl. FR-ENQ-01, FR-ENQ-02. */
    public String getPhone() { return phone; }

    /** Sets the enquirer phone number. Callers: EnquiryService. FR-ENQ-01. */
    public void setPhone(String phone) { this.phone = phone; }

    /** Returns the preferred contact method (EMAIL or PHONE). Callers: EnquiryApiImpl. FR-ENQ-01. */
    public String getPreferredContactMethod() { return preferredContactMethod; }

    /** Sets the preferred contact method. Callers: EnquiryService. FR-ENQ-01. */
    public void setPreferredContactMethod(String preferredContactMethod) { this.preferredContactMethod = preferredContactMethod; }

    /** Returns the enquiry source channel. Callers: EnquiryApiImpl, statistics. FR-ENQ-06. */
    public SourceType getSource() { return source; }

    /** Sets the enquiry source channel. Callers: EnquiryService. FR-ENQ-06. */
    public void setSource(SourceType source) { this.source = source; }

    /** Returns the live IIT programme ID when matched. Callers: EnquiryService. FR-ENQ-06, FR-ENQ-08. */
    public String getProgrammeId() { return programmeId; }

    /** Sets the IIT programme ID. Callers: EnquiryService. FR-ENQ-06, FR-ENQ-08. */
    public void setProgrammeId(String programmeId) { this.programmeId = programmeId; }

    /** Returns the programme name or free-text label. Callers: EnquiryService, EnquiryApiImpl. FR-ENQ-01, FR-ENQ-08. */
    public String getProgramme() { return programme; }

    /** Sets the programme name or free-text label. Callers: EnquiryService. FR-ENQ-01, FR-ENQ-08. */
    public void setProgramme(String programme) { this.programme = programme; }

    /** Returns the selected intake label. Callers: EnquiryApiImpl search/filter. FR-ENQ-06. */
    public String getIntake() { return intake; }

    /** Sets the selected intake label. Callers: EnquiryService. FR-ENQ-06. */
    public void setIntake(String intake) { this.intake = intake; }

    /** Returns the intake year. Callers: EnquiryApiImpl search/filter. FR-ENQ-06. */
    public Integer getIntakeYear() { return intakeYear; }

    /** Sets the intake year. Callers: EnquiryService. FR-ENQ-06. */
    public void setIntakeYear(Integer intakeYear) { this.intakeYear = intakeYear; }

    /** Returns the optional help note. Callers: EnquiryApiImpl. FR-ENQ-01. */
    public String getHelpMessage() { return helpMessage; }

    /** Sets the optional help note. Callers: EnquiryService. FR-ENQ-01. */
    public void setHelpMessage(String helpMessage) { this.helpMessage = helpMessage; }

    /** Returns the marketing campaign code/ID. Callers: EnquiryService, statistics. FR-ENQ-06. */
    public String getCampaignId() { return campaignId; }

    /** Sets the marketing campaign code/ID. Callers: EnquiryService. FR-ENQ-06. */
    public void setCampaignId(String campaignId) { this.campaignId = campaignId; }

    /** Returns the plain Dev4 marketing event ID. Callers: EnquiryService, statistics. FR-ENQ-06. */
    public Long getEventId() { return eventId; }

    /** Sets the plain Dev4 marketing event ID. Callers: EnquiryService. FR-ENQ-06. */
    public void setEventId(Long eventId) { this.eventId = eventId; }

    /** Returns the matched existing enquiry refNo if reused. Callers: DuplicateCheckService. FR-ENQ-02. */
    public String getDuplicateOfRefNo() { return duplicateOfRefNo; }

    /** Sets the matched existing enquiry refNo. Callers: EnquiryService. FR-ENQ-02. */
    public void setDuplicateOfRefNo(String duplicateOfRefNo) { this.duplicateOfRefNo = duplicateOfRefNo; }

    /** Returns whether contact consent was granted. Callers: EnquiryService, EnquiryApiImpl. FR-ENQ-03. */
    public boolean isContactConsent() { return contactConsent; }

    /** Sets contact consent. Callers: EnquiryService. FR-ENQ-03. */
    public void setContactConsent(boolean contactConsent) { this.contactConsent = contactConsent; }

    /** Returns whether marketing consent was granted. Callers: EnquiryApiImpl, Dev1 RecipientApi. FR-ENQ-03, FR-ENQ-06. */
    public boolean isMarketingConsent() { return marketingConsent; }

    /** Sets marketing consent. Callers: EnquiryService. FR-ENQ-03, FR-ENQ-06. */
    public void setMarketingConsent(boolean marketingConsent) { this.marketingConsent = marketingConsent; }

    /** Returns the creation timestamp (UTC). Callers: retention, search. FR-ENQ-09. */
    public Instant getCreatedAt() { return createdAt; }

    /** Returns the last update timestamp (UTC). Callers: retention, status. FR-ENQ-09. */
    public Instant getUpdatedAt() { return updatedAt; }
}
