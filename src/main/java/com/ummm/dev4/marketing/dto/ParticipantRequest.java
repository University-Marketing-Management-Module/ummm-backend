package com.ummm.dev4.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Registers an enquiry for an event. refNo is the enquiry reference number.
public record ParticipantRequest(@NotBlank @Size(max = 50) String refNo) {
}