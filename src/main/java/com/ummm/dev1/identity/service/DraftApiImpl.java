package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.DraftApi;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** STUB: keeps drafts in memory (lost on restart). Real database storage (FR-APP-06) comes in a later sprint. Owner: Dev1. */
@Service
public class DraftApiImpl implements DraftApi {
    private final Map<String, String> drafts = new ConcurrentHashMap<>();

    @Override public String get(String refNo) { return drafts.getOrDefault(refNo, "{}"); }
    @Override public void save(String refNo, String json) { drafts.put(refNo, json); }
    @Override public void markSubmitted(String refNo) { drafts.remove(refNo); }
    @Override public List<String> listUnsubmitted(Instant olderThan) { return List.of(); }
}