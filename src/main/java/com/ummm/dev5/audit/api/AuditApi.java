package com.ummm.dev5.audit.api;

/** Owner: Dev5 (audit). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface AuditApi {
    void log(String actor, String action, String entityType, String refNo, String details);
}
