package com.ummm.dev1.identity.api;

import java.util.Optional;

/** Owner: Dev1 (identity). Tokens for links in emails (for example the application link). Other modules may use ONLY this package. */
public interface LinkTokenApi {
    /** What a valid link token carries. */
    record LinkTokenInfo(String refNo, String purpose) {}

    /** Creates a signed link token for the given reference number and purpose (see TokenPurposes). */
    String issue(String refNo, String purpose);

    /** Returns empty if the token is invalid, expired, not a link token, or issued for another purpose. */
    Optional<LinkTokenInfo> validate(String linkToken, String expectedPurpose);
}