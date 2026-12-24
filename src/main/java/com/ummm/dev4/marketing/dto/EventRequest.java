package com.ummm.dev4.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

// Create or edit an event (FR-EVT-01, FR-EVT-02). The date is written as yyyy-MM-dd.
// programmeCodes is the list of related programme codes and may be empty or left out.
public record EventRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull LocalDate eventDate,
        @Size(max = 255) String location,
        @Size(max = 2000) String description,
        List<String> programmeCodes
) {
}