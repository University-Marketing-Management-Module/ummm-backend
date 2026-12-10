package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.api.SourceApi;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SourceApiImplTest {

    private final SourceApiImpl api = new SourceApiImpl();

    @Test
    void sourcesMatchTheSharedSourceTypes() {
        assertEquals(
                List.of("WEB", "SOCIAL_MEDIA", "EVENT", "WALK_IN", "TELEPHONE", "CAMPAIGN"),
                api.sources());
    }

    @Test
    void eventsReturnsSampleData() {
        assertFalse(api.events().isEmpty());
    }

    @Test
    void knownCampaignCodeIsFoundIgnoringCase() {
        SourceApi.CampaignDto campaign = api.campaign(" sample-cmp ");

        assertNotNull(campaign);
        assertEquals("SAMPLE-CMP", campaign.code());
    }

    @Test
    void unknownOrMissingCampaignCodeReturnsNull() {
        assertNull(api.campaign("NOPE"));
        assertNull(api.campaign(null));
    }
}