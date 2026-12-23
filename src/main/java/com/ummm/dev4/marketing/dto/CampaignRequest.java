package com.ummm.dev4.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// Create or edit a campaign. Dates are written as yyyy-MM-dd.
// code is required when creating. When editing it may be left out, but it cannot be changed.
// active may be left out: a new campaign is active, an edited one keeps its value.
public record CampaignRequest(
        @Size(max = 50) String code,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 2000) String description,
        LocalDate startDate,
        LocalDate endDate,
        Boolean active
) {
}