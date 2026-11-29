package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.TemplateApi;
import org.springframework.stereotype.Service;

/** STUB: returns sample template text. Real templates per source institution (SRS 1.1) come later. Owner: Dev1. */
@Service
public class TemplateApiImpl implements TemplateApi {
    @Override
    public String get(String templateCode, String sourceInstitution) {
        return "Hello {name}, this is a sample template for " + templateCode + " (" + sourceInstitution + "). Reference: {refNo}.";
    }
}