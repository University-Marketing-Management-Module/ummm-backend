package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.EnquiryFlag;
import com.ummm.dev5.routing.enums.FlagStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for enquiry_flag. Used by FlagService. */
public interface EnquiryFlagRepository extends JpaRepository<EnquiryFlag, Long> {

    /** Looks for a flag of this exact pair in this exact order and status. */
    Optional<EnquiryFlag> findFirstByRefNoAndOtherRefNoAndStatus(String refNo, String otherRefNo, FlagStatus status);

    /** NEW (T7): one page of flags with the given status (the review screen normally asks for OPEN). */
    Page<EnquiryFlag> findByStatus(FlagStatus status, Pageable pageable);
}