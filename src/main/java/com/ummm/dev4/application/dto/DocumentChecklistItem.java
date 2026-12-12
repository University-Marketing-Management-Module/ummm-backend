package com.ummm.dev4.application.dto;

import java.time.Instant;

// One line of the document checklist.
// verificationStatus is null (not uploaded), PENDING, VERIFIED or UNCLEAR.
public record DocumentChecklistItem(
        Long documentId,
        String documentCode,
        String documentName,
        boolean mandatory,
        String uploadStatus,
        String fileName,
        Long fileSize,
        Instant uploadedAt,
        String verificationStatus,
        String verificationRemarks
) {
}