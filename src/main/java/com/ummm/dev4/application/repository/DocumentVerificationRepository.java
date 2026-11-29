package com.ummm.dev4.application.repository;

import com.ummm.dev4.application.entity.DocumentVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Database operations for document verification history.
@Repository
public interface DocumentVerificationRepository
        extends JpaRepository<DocumentVerification, Long> {

    // The latest result is the current one.
    Optional<DocumentVerification> findFirstByDocumentIdOrderByVerifiedAtDesc(Long documentId);

    List<DocumentVerification> findByDocumentIdOrderByVerifiedAtDesc(Long documentId);
}