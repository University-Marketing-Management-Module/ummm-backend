package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.RecipientApi;
import org.springframework.stereotype.Service;

/** STUB: always allows the message. Real guardian and marketing-consent rules (FR-COM-06, 07) come in a later sprint. Owner: Dev1. */
@Service
public class RecipientApiImpl implements RecipientApi {
    @Override
    public RecipientResult resolve(String refNo, String messageType) {
        return new RecipientResult("test.recipient@example.com", "EMAIL", true, "stub: no rules applied yet");
    }
}