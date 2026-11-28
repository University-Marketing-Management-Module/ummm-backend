package com.ummm.dev1.identity.api;

/** Owner: Dev1 (identity). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface ApplicantAccountApi {
    /** Creates applicant account + credentials after submission; returns account id. */
    Long createFromApplication(String refNo);
}
