package com.ummm.dev1.identity.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev1.identity.api.DraftApi;
import com.ummm.dev1.identity.entity.ApplicationDraft;
import com.ummm.dev1.identity.repository.ApplicationDraftRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Application drafts stored in PostgreSQL by reference number (FR-APP-06). The DraftApi signatures are unchanged from the Sprint 1 stub.
 * A submitted draft is kept but can no longer be changed. Owner: Dev1.
 */
@Service
public class DraftApiImpl implements DraftApi {
    static final int MAX_JSON_LENGTH = 200_000;

    private final ApplicationDraftRepository drafts;
    private final ObjectMapper mapper;

    public DraftApiImpl(ApplicationDraftRepository drafts, ObjectMapper mapper) {
        this.drafts = drafts;
        this.mapper = mapper;
    }

    /** The draft JSON, or "{}" when there is none yet. */
    @Override
    @Transactional(readOnly = true)
    public String get(String refNo) {
        return drafts.findByRefNo(refNo).map(ApplicationDraft::getDraftJson).orElse("{}");
    }

    @Override
    @Transactional
    public void save(String refNo, String json) {
        requireRefNo(refNo);
        requireJsonObject(json);
        ApplicationDraft draft = drafts.findByRefNo(refNo).orElseGet(() -> {
            ApplicationDraft created = new ApplicationDraft();
            created.setRefNo(refNo);
            return created;
        });
        if (draft.isSubmitted()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This application was already submitted");
        }
        draft.setDraftJson(json);
        draft.setUpdatedAt(Instant.now());
        drafts.save(draft);
    }

    /** Marks the draft as submitted so reminders stop. Does nothing when no draft exists. */
    @Override
    @Transactional
    public void markSubmitted(String refNo) {
        drafts.findByRefNo(refNo).ifPresent(draft -> {
            draft.setSubmitted(true);
            draft.setUpdatedAt(Instant.now());
            drafts.save(draft);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> listUnsubmitted(Instant olderThan) {
        return drafts.findUnsubmittedRefNosBefore(olderThan);
    }

    private void requireRefNo(String refNo) {
        if (refNo == null || refNo.isBlank() || refNo.length() > 40) {
            throw new IllegalArgumentException("A reference number of 1 to 40 characters is required");
        }
    }

    private void requireJsonObject(String json) {
        if (json == null || json.isBlank() || json.length() > MAX_JSON_LENGTH) {
            throw new IllegalArgumentException("Draft must be a JSON object of at most " + MAX_JSON_LENGTH + " characters");
        }
        try {
            JsonNode node = mapper.readTree(json);
            if (node == null || !node.isObject()) throw new IllegalArgumentException("Draft must be a JSON object");
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Draft must be valid JSON");
        }
    }
}