package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.api.SourceApi;
import com.ummm.dev4.marketing.dto.SourceOption;
import com.ummm.dev4.marketing.dto.SourcesResponse;
import org.springframework.stereotype.Service;

import java.util.List;

// Builds the answer of GET /sources (FR-EVT-05): the lists the enquiry forms need so that
// every enquiry can record where it came from.
@Service
public class SourceService {

    private final SourceApi sourceApi;

    public SourceService(SourceApi sourceApi) {
        this.sourceApi = sourceApi;
    }

    // cmp is the tracking code from the link (?cmp=OPEN-DAY-2027). It may be null or blank.
    // An unknown, invalid or switched-off code is not an error: campaign is simply null.
    public SourcesResponse sources(String cmp) {
        List<SourceOption> sources = sourceApi.sources().stream()
                .map(code -> new SourceOption(code, label(code)))
                .toList();
        SourceApi.CampaignDto campaign = cmp == null || cmp.isBlank() ? null : sourceApi.campaign(cmp);
        return new SourcesResponse(sources, sourceApi.events(), sourceApi.campaigns(), campaign);
    }

    // The name shown to people. The same texts as the source_type table (migration V408).
    // A source added later without a text here is shown as its code, for example "NEW_SOURCE" as "NEW SOURCE".
    static String label(String code) {
        return switch (code) {
            case "WEB" -> "Web portal";
            case "SOCIAL_MEDIA" -> "Social media";
            case "EVENT" -> "Event";
            case "WALK_IN" -> "Walk-in";
            case "TELEPHONE" -> "Telephone";
            case "CAMPAIGN" -> "Campaign";
            default -> code.replace('_', ' ');
        };
    }
}