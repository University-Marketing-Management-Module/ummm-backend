package com.ummm.dev4.marketing.dto;

import java.time.LocalDate;

// A campaign as shown to staff.
public record CampaignResponse(
        Long id,
        String code,
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
}