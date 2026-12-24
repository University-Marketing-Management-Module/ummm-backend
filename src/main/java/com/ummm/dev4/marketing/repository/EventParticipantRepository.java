package com.ummm.dev4.marketing.repository;

import com.ummm.dev4.marketing.entity.EventParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Database operations for event participants.
@Repository
public interface EventParticipantRepository extends JpaRepository<EventParticipant, Long> {

    // Earliest registration first.
    List<EventParticipant> findByEventIdOrderByRegisteredAtAscIdAsc(Long eventId);

    Optional<EventParticipant> findByEventIdAndRefNo(Long eventId, String refNo);

    boolean existsByEventIdAndRefNo(Long eventId, String refNo);

    long countByEventId(Long eventId);

    long countByEventIdAndAttendedTrue(Long eventId);
}