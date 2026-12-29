package com.ummm.dev2.enquiry.repository;

import com.ummm.dev2.enquiry.entity.Enquiry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Enquiry}, including specification search and SQL GROUP BY statistics.
 * Callers: EnquiryService, DuplicateCheckService, EnquiryStatusService, EnquiryApiImpl, EnquiryRetentionApiImpl.
 * FRs covered: FR-ENQ-01 to FR-ENQ-09.
 */
@Repository
public interface EnquiryRepository extends JpaRepository<Enquiry, Long>, JpaSpecificationExecutor<Enquiry> {

    /** Returns the next reference number value from PostgreSQL sequence {@code enquiry_ref_seq} (starts at 1044). FR-ENQ-05. */
    @Query(value = "SELECT nextval('enquiry_ref_seq')", nativeQuery = true)
    long nextRefNumber();

    /** Finds an enquiry by its unique reference number (e.g. ENQ-1044). FR-ENQ-05, FR-ENQ-09. */
    Optional<Enquiry> findByRefNo(String refNo);

    /** Checks whether a reference number already exists. FR-ENQ-05. */
    boolean existsByRefNo(String refNo);

    /**
     * Finds candidate rows matching email (case-insensitive) or either the normalized or raw phone value.
     * Callers: DuplicateCheckService. FR-ENQ-02.
     */
    @Query("""
            SELECT e FROM Enquiry e
            WHERE LOWER(e.email) = LOWER(:email)
               OR e.phone = :normalizedPhone
               OR e.phone = :rawPhone
            """)
    List<Enquiry> findByEmailOrPhoneCandidates(
            @Param("email") String email,
            @Param("normalizedPhone") String normalizedPhone,
            @Param("rawPhone") String rawPhone);

    /** Finds enquiries untouched before the retention cutoff. FR-ENQ-01. */
    List<Enquiry> findByUpdatedAtBefore(Instant cutoff);

    /** Counts enquiries grouped by source in the database. FR-ENQ-06. */
    @Query("SELECT COALESCE(CAST(e.source AS string), 'UNKNOWN'), COUNT(e) FROM Enquiry e GROUP BY e.source")
    List<Object[]> countBySource();

    /** Counts enquiries grouped by programme in the database. FR-ENQ-06. */
    @Query("SELECT COALESCE(e.programme, 'UNKNOWN'), COUNT(e) FROM Enquiry e GROUP BY e.programme")
    List<Object[]> countByProgramme();

    /** Counts enquiries grouped by entryPath in the database. FR-ENQ-06. */
    @Query("SELECT COALESCE(CAST(e.entryPath AS string), 'UNKNOWN'), COUNT(e) FROM Enquiry e GROUP BY e.entryPath")
    List<Object[]> countByEntryPath();

    /** Counts enquiries grouped by status in the database. FR-ENQ-06. */
    @Query("SELECT COALESCE(e.status, 'UNKNOWN'), COUNT(e) FROM Enquiry e GROUP BY e.status")
    List<Object[]> countByStatus();

    /** Counts enquiries grouped by campaignId in the database. FR-ENQ-06. */
    @Query("SELECT COALESCE(e.campaignId, 'UNKNOWN'), COUNT(e) FROM Enquiry e GROUP BY e.campaignId")
    List<Object[]> countByCampaignId();

    /** Counts enquiries grouped by eventId in the database. FR-ENQ-06. */
    @Query("SELECT COALESCE(CAST(e.eventId AS string), 'UNKNOWN'), COUNT(e) FROM Enquiry e GROUP BY e.eventId")
    List<Object[]> countByEventId();
}
