package com.ummm.dev3.communication.repository;

import com.ummm.dev3.communication.entity.ChatbotConversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface ChatbotConversationRepository extends JpaRepository<ChatbotConversation, Long> {

    Optional<ChatbotConversation> findBySessionId(String sessionId);

    Page<ChatbotConversation> findByHandoverRequested(boolean handoverRequested, Pageable pageable);

    long countByStartedAtGreaterThanEqualAndStartedAtLessThan(OffsetDateTime from, OffsetDateTime to);

    long countByHandoverRequestedTrueAndStartedAtGreaterThanEqualAndStartedAtLessThan(
            OffsetDateTime from, OffsetDateTime to);
}
