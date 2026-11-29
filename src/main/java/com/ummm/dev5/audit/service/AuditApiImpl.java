package com.ummm.dev5.audit.service;

import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.stereotype.Service;

/**
 * Real implementation of the AuditApi contract that all modules use.
 * It only forwards the call to AuditService.
 * The log() signature must never change (see docs/API_CONTRACT.md). SRS 1.3.
 */
@Service
public class AuditApiImpl implements AuditApi {

    private final AuditService service;

    // Spring injects the service automatically
    public AuditApiImpl(AuditService service) {
        this.service = service;
    }

    /** Called by other modules on every state change. */
    @Override
    public void log(String actor, String action, String entityType, String refNo, String details) {
        service.log(actor, action, entityType, refNo, details);
    }
}