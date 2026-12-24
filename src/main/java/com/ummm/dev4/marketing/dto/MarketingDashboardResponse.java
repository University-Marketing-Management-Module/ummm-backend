package com.ummm.dev4.marketing.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// The marketing dashboard (formulas: docs/MARKETING_METRICS.md).
// A value that cannot be worked out yet is null and the screen shows "-":
//   leads and costPerLead are null until the enquiry module can count enquiries per campaign (DEV02),
//   roi is null when nothing was spent.
public record MarketingDashboardResponse(List<CampaignRow> campaigns, List<EventRow> events) {

    public record CampaignRow(
            Long id,
            String code,
            String name,
            boolean active,
            BigDecimal spend,
            BigDecimal revenue,
            BigDecimal roi,
            Long leads,
            BigDecimal costPerLead
    ) {
    }

    public record EventRow(
            Long id,
            String name,
            LocalDate eventDate,
            BigDecimal spend,
            BigDecimal revenue,
            BigDecimal roi,
            long registeredCount,
            long attendedCount
    ) {
    }
}