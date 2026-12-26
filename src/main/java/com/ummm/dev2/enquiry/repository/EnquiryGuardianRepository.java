package com.ummm.dev2.enquiry.repository;

import com.ummm.dev2.enquiry.entity.EnquiryGuardian;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link EnquiryGuardian}.
 * Purpose: persists and retrieves guardian details/consent for UNDER_18 enquiries.
 * Callers: EnquiryService, EnquiryApiImpl. FR-ENQ-07.
 */
@Repository
public interface EnquiryGuardianRepository extends JpaRepository<EnquiryGuardian, Long> {

    /** Finds guardian details by internal enquiry ID. Callers: EnquiryService, EnquiryApiImpl. FR-ENQ-07. */
    Optional<EnquiryGuardian> findByEnquiryId(Long enquiryId);
}
