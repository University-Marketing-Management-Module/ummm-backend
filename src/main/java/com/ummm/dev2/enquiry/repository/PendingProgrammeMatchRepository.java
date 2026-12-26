package com.ummm.dev2.enquiry.repository;

import com.ummm.dev2.enquiry.entity.PendingProgrammeMatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link PendingProgrammeMatch}.
 * Purpose: stores and retrieves enquiries needing post-outage programme matching.
 * Callers: EnquiryService. FR-ENQ-08.
 */
@Repository
public interface PendingProgrammeMatchRepository extends JpaRepository<PendingProgrammeMatch, Long> {

    /** Finds a pending match record by internal enquiry ID. Callers: EnquiryService. FR-ENQ-08. */
    Optional<PendingProgrammeMatch> findByEnquiryId(Long enquiryId);

    /** Lists unmatched pending programme records oldest first. Callers: EnquiryService. FR-ENQ-08. */
    List<PendingProgrammeMatch> findByMatchedAtIsNullOrderByCreatedAtAsc();
}
