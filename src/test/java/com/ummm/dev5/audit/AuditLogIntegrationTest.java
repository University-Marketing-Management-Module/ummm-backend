
package com.ummm.dev5.audit;

import static org.junit.jupiter.api.Assertions.*;

import com.ummm.dev5.audit.service.AuditApiImpl;
import com.ummm.dev5.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class AuditLogIntegrationTest {

    @Autowired
    private AuditApiImpl auditApi;

    @Autowired
    private AuditLogRepository repository;

    @Test
    void shouldCreateAuditLogInDatabase() {

        String refNo = "ENQ-REAL-TEST-001";

        auditApi.log(
                "staff-7",
                "ENQUIRY_CREATED",
                "ENQUIRY",
                refNo,
                "{\"message\":\"Real database integration test\"}"
        );

        var saved = repository.findAll().stream()
                .filter(log -> refNo.equals(log.getRefNo()))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("Audit log was not saved"));

        assertEquals("staff-7", saved.getActor());
        assertEquals("ENQUIRY_CREATED", saved.getAction());
        assertEquals("ENQUIRY", saved.getEntityType());
        assertNotNull(saved.getCreatedAt());
    }
}
