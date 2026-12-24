package com.ummm.dev1.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ummm.dev1.identity.api.DraftApi;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Draft storage against the real database (FR-APP-06). Needs PostgreSQL running. Each test rolls back. Owner: Dev1. */
@SpringBootTest
@Transactional
class DraftStorageIntegrationTest {
    @Autowired DraftApi drafts;

    private String ref() { return "ENQ-TEST-" + UUID.randomUUID().toString().substring(0, 8); }

    @Test void savedDraftCanBeReadBack() {
        String ref = ref();
        drafts.save(ref, "{\"name\":\"Asha\"}");
        assertEquals("{\"name\":\"Asha\"}", drafts.get(ref));
    }

    @Test void unknownDraftReturnsEmptyJson() {
        assertEquals("{}", drafts.get(ref()));
    }

    @Test void savingAgainReplacesTheContent() {
        String ref = ref();
        drafts.save(ref, "{\"step\":1}");
        drafts.save(ref, "{\"step\":2}");
        assertEquals("{\"step\":2}", drafts.get(ref));
    }

    @Test void invalidOrNonObjectJsonIsRejected() {
        String ref = ref();
        assertThrows(IllegalArgumentException.class, () -> drafts.save(ref, "{bad"));
        assertThrows(IllegalArgumentException.class, () -> drafts.save(ref, "[1,2,3]"));
        assertThrows(IllegalArgumentException.class, () -> drafts.save(ref, ""));
        assertThrows(IllegalArgumentException.class, () -> drafts.save("", "{}"));
    }

    @Test void aSubmittedDraftCannotBeChanged() {
        String ref = ref();
        drafts.save(ref, "{\"step\":1}");
        drafts.markSubmitted(ref);
        assertThrows(ResponseStatusException.class, () -> drafts.save(ref, "{\"step\":2}"));
        assertEquals("{\"step\":1}", drafts.get(ref));
    }

    @Test void markingAnUnknownDraftSubmittedDoesNothing() {
        drafts.markSubmitted(ref());
    }

    @Test void onlyOldUnsubmittedDraftsAreListedForReminders() {
        String open = ref();
        String done = ref();
        drafts.save(open, "{\"step\":1}");
        drafts.save(done, "{\"step\":1}");
        drafts.markSubmitted(done);

        assertTrue(drafts.listUnsubmitted(Instant.now().plusSeconds(60)).contains(open));
        assertFalse(drafts.listUnsubmitted(Instant.now().plusSeconds(60)).contains(done));
        assertFalse(drafts.listUnsubmitted(Instant.now().minusSeconds(3600)).contains(open));
    }
}