package com.ummm.dev3.communication.api;
import java.util.*;
import java.time.Instant;
import com.ummm.shared.response.PageResponse;

/** Owner: Dev3 (communication). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface NotificationApi {
    /** Only Dev3 sends email/SMS. Returns message id. */
    String send(String to, String channel, String templateCode, Map<String,Object> params);
}
