package com.ummm.dev1.identity.api;
import java.util.*;
import java.time.Instant;
import com.ummm.shared.response.PageResponse;

/** Owner: Dev1 (identity). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface DraftApi {
    String get(String refNo);
    void save(String refNo, String json);
    void markSubmitted(String refNo);
    /** refNos of unsubmitted drafts older than the given time (Dev3 reminders). */
    List<String> listUnsubmitted(Instant olderThan);
}
