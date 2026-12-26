package com.ummm.dev2.enquiry.repository;

import com.ummm.dev2.enquiry.entity.Enquiry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Enquiry}.
 * Purpose: database persistence access for enquiries, sequence-based ENQ ref numbers, search, and statistics.
 * Callers: EnquiryService, DuplicateCheckService, EnquiryApiImpl. FR-ENQ-01 to FR-ENQ-09.
 */
@Repository
public interface EnquiryRepository extends JpaRepository<Enquiry, Long> {

    /** Returns the next reference number value from PostgreSQL sequence {@code enquiry_ref_seq} (starts at 1044). FR-ENQ-05. */
    @Query(value = "SELECT nextval('enquiry_ref_seq')", nativeQuery = true)
    long nextRefNumber();

    /** Finds an enquiry by its unique reference number (e.g. ENQ-1044). Callers: services, EnquiryApiImpl. FR-ENQ-05, FR-ENQ-09. */
    Optional<Enquiry> findByRefNo(String refNo);

    /** Checks whether a reference number already exists. Callers: EnquiryService. FR-ENQ-05. */
    boolean existsByRefNo(String refNo);

    /** Finds exact email + phone matches for duplicate detection. Callers: DuplicateCheckService. FR-ENQ-02. */
    List<Enquiry> findByEmailIgnoreCaseAndPhone(String email, String phone);

    /** Finds enquiries sharing either email or phone for shared-contact flagging. Callers: DuplicateCheckService. FR-ENQ-02. */
    List<Enquiry> findByEmailIgnoreCaseOrPhone(String email, String phone);

    /** Finds enquiries untouched before the retention cutoff. Callers: retention job. FR-ENQ-01. */
    List<Enquiry> findByUpdatedAtBefore(Instant cutoff);
}
