package com.ummm.dev5.registration.dto;

import java.time.Instant;

public record RegistrationResponse(Long id, Long applicationId, String refNo,
                                   boolean physicalDocsVerified, String iitId, String partnerId, Instant createdAt) {}