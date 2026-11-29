package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.ApplicantAccountApi;
import org.springframework.stereotype.Service;

/**
 * STUB: returns a fixed id. Real version (FR-ACC-02, 03): create an APPLICANT user_account,
 * generate a temporary password, store it hashed and send the credentials through NotificationApi. Owner: Dev1.
 */
@Service
public class ApplicantAccountApiImpl implements ApplicantAccountApi {
    @Override public Long createFromApplication(String refNo) { return 1L; }
}