
package com.ummm.dev3.communication.repository;

import com.ummm.dev3.communication.entity.MessageLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MessageLogRepository
        extends JpaRepository<MessageLog, Long> {

    /**
     * Finds messages by delivery status.
     * Called by MessageService.
     * Covers FR-COM-03.
     */
    Page<MessageLog> findByStatusIgnoreCase(
            String status,
            Pageable pageable);

    /**
     * Finds messages by recipient email.
     * Called by MessageService.
     * Covers FR-COM-03.
     */
    Page<MessageLog> findByRecipientContainingIgnoreCase(
            String recipient,
            Pageable pageable);

    /**
     * Finds messages by status and recipient.
     * Called by MessageService.
     * Covers FR-COM-03.
     */
    Page<MessageLog> findByStatusIgnoreCaseAndRecipientContainingIgnoreCase(
            String status,
            String recipient,
            Pageable pageable);

    /**
     * Finds messages by student reference number.
     * Called by MessageService.
     * Covers FR-COM-03.
     */
    Page<MessageLog> findByReferenceNumberContainingIgnoreCase(
            String referenceNumber,
            Pageable pageable);

    /**
     * Finds messages by status and student reference number.
     * Called by MessageService.
     * Covers FR-COM-03.
     */
    Page<MessageLog> findByStatusIgnoreCaseAndReferenceNumberContainingIgnoreCase(
            String status,
            String referenceNumber,
            Pageable pageable);

    /** Counts for the engagement report (FR-COM-10). */
    long countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            String status, java.time.OffsetDateTime from, java.time.OffsetDateTime to);

    long countByTemplateCodeStartingWithAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            String prefix, String status, java.time.OffsetDateTime from, java.time.OffsetDateTime to);
}
