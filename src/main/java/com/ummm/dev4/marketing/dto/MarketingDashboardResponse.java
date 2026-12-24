package com.ummm.dev4.marketing.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// The marketing dashboard (formulas: docs/MARKETING_METRICS.md).
// A value that cannot be worked out yet is null and the screen shows "-":
//   leads and costPerLead are null until the enquiry module can count enquiries per campaign (DEV02),
//   roi is null when nothing was spent.
// leadsAreDemo is true only when the app was started with the demo switch (ummm.marketing.demo-leads=true):
// then leads are made-up sample numbers and the screen must say "demo data".
public record MarketingDashboardResponse(List<CampaignRow> campaigns, List<EventRow> events, boolean leadsAreDemo) {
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