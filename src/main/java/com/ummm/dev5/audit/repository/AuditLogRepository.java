package com.ummm.dev5.audit.repository;

import com.ummm.dev5.audit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Database access for audit_log. Used only by AuditService.
 * JpaRepository gives save(), findById() and so on.
 * JpaSpecificationExecutor lets the service build a search with optional filters.
 */
public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {}