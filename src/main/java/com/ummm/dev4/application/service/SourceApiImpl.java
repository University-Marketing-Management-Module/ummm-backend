package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.api.SourceApi;
import com.ummm.shared.enums.SourceType;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

// Sprint 1 stub of SourceApi: sample data so other modules can code against it.
// Replace events() and campaign() with database reads when the CRUD tasks (T9, T11) are built.
@Service
public class SourceApiImpl implements SourceApi {

    private static final CampaignDto SAMPLE_CAMPAIGN =
            new CampaignDto("SAMPLE-CMP", "Sample Campaign");

    // The agreed enquiry sources, from the shared enum.
    @Override
    public List<String> sources() {
        return Arrays.stream(SourceType.values()).map(Enum::name).toList();
    }

    // Sample events (stub).
    @Override
    public List<EventDto> events() {
        return List.of(
                new EventDto(1L, "Sample Open Day"),
                new EventDto(2L, "Sample Education Fair"));
    }

    // Returns the campaign for a ?cmp= tracking code, or null if the code is unknown (stub).
    @Override
    public CampaignDto campaign(String code) {
        if (code != null && SAMPLE_CAMPAIGN.code().equalsIgnoreCase(code.trim())) {
            return SAMPLE_CAMPAIGN;
        }
        return null;
    }
}