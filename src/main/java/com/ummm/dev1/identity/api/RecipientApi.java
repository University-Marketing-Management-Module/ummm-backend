package com.ummm.dev1.identity.api;

/** Owner: Dev1 (identity). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface RecipientApi {
    record RecipientResult(String to, String channel, boolean allowed, String reason) {}
    /** Guardian if under 18 until consent; blocks campaign mail without marketing consent. */
    RecipientResult resolve(String refNo, String messageType);
}
