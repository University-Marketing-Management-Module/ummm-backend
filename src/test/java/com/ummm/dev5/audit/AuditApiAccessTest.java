package com.ummm.dev5.audit;
import com.ummm.dev5.audit.api.AuditApi;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.hibernate.validator.internal.util.Contracts.assertNotNull;

@SpringBootTest
class AuditApiAccessTest {

    @Autowired
    private AuditApi auditApi;

    @Test
    void otherModulesCanAccessAuditApi() {
        assertNotNull(auditApi);

        auditApi.log(
                "staff-7",
                "ENQUIRY_CREATED",
                "ENQUIRY",
                "ENQ-API-ACCESS-001",
                "{\"message\":\"Testing shared AuditApi access\"}"
        );
    }
}