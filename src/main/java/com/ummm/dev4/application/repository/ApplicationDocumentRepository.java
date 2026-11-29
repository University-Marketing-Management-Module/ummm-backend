package com.ummm.dev4.application.repository;

import com.ummm.dev4.application.entity.ApplicationDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Database operations for application documents.
@Repository
public interface ApplicationDocumentRepository
        extends JpaRepository<ApplicationDocument, Long> {

    List<ApplicationDocument> findByApplicationId(Long applicationId);

    Optional<ApplicationDocument> findByApplicationIdAndDocumentCode(
            Long applicationId, String documentCode);
}