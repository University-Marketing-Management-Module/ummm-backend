package com.ummm.dev4.application.dto;

import java.util.List;

// The whole checklist of an application.
public record DocumentChecklistResponse(
        Long applicationId,
        String refNo,
        String documentStatus,
        List<DocumentChecklistItem> documents
) {
}