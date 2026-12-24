package com.ummm.dev1.identity.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IdentityStubApisTest {

    @Test void recipientStubAllowsEmail() {
        var result = new RecipientApiImpl().resolve("ENQ-1", "CONFIRMATION");
        assertTrue(result.allowed());
        assertEquals("EMAIL", result.channel());
    }

    @Test void applicantStubReturnsAnId() {
        assertNotNull(new ApplicantAccountApiImpl().createFromApplication("ENQ-1"));
    }

    @Test void templateStubMentionsTheCode() {
        assertTrue(new TemplateApiImpl().get("ENQ_CONFIRMATION", "IIT").contains("ENQ_CONFIRMATION"));
    }
}