package com.ummm.dev4.marketing.dto;

import com.ummm.dev4.marketing.api.SourceApi;

import java.util.List;

// Everything a form needs to say "where did you hear about us?".
//   sources    the agreed enquiry sources
//   events     marketing events (for staff-entered enquiries from an event)
//   campaigns  active campaigns
//   campaign   the campaign of the ?cmp= code in the link, or null when there is no code or it is not valid
public record SourcesResponse(
        List<SourceOption> sources,
        List<SourceApi.EventDto> events,
        List<SourceApi.CampaignDto> campaigns,
        SourceApi.CampaignDto campaign
) {
}