package com.ummm.dev5.registration.dto;

import jakarta.validation.constraints.Size;

/** All optional: send only what changes. */
public record RegistrationUpdateRequest(Boolean physicalDocsVerified,
                                        @Size(max = 50) String iitId, @Size(max = 50) String partnerId) {}