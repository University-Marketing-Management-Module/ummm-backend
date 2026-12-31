package com.ummm.dev4.application.repository;

import com.ummm.dev4.application.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import java.util.Optional;

// Provides database operations for DEV 04 applications.
@Repository
public interface ApplicationRepository
        extends JpaRepository<Application, Long>, JpaSpecificationExecutor<Application> {

    // Finds an application using its original enquiry reference.
    Optional<Application> findByRefNo(String refNo);
}