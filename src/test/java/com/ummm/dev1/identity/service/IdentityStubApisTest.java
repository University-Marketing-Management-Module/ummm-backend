package com.ummm.dev1.identity.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IdentityStubApisTest {

    @Test void savedDraftCanBeReadBack() {
        DraftApiImpl drafts = new DraftApiImpl();
        drafts.save("ENQ-1", "{\"name\":\"A\"}");
        assertEquals("{\"name\":\"A\"}", drafts.get("ENQ-1"));
    }

    @Test void unknownDraftReturnsEmptyJson() {
        assertEquals("{}", new DraftApiImpl().get("ENQ-404"));
    }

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