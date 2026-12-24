package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.api.SourceApi;
import com.ummm.dev4.marketing.dto.SourceOption;
import com.ummm.dev4.marketing.dto.SourcesResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Tests the answer of GET /sources.
@ExtendWith(MockitoExtension.class)
class SourceServiceTest {

    @Mock private SourceApi sourceApi;

    private SourceService service() {
        return new SourceService(sourceApi);
    }

    private void stubLists() {
        when(sourceApi.sources()).thenReturn(List.of("WEB", "WALK_IN"));
        when(sourceApi.events()).thenReturn(List.of(new SourceApi.EventDto(1L, "Open Day")));
        when(sourceApi.campaigns()).thenReturn(List.of(new SourceApi.CampaignDto("OPEN-DAY-2027", "Open Day 2027")));
    }

    // Every source has a code (saved) and a name (shown).
    @Test
    void sourcesHaveCodeAndName() {
        stubLists();

        SourcesResponse response = service().sources(null);

        assertEquals(List.of(new SourceOption("WEB", "Web portal"), new SourceOption("WALK_IN", "Walk-in")),
                response.sources());
        assertEquals(1, response.events().size());
        assertEquals("OPEN-DAY-2027", response.campaigns().get(0).code());
    }

    // No code in the link: no campaign lookup at all.
    @Test
    void noCmpMeansNoCampaignLookup() {
        stubLists();

        assertNull(service().sources(null).campaign());
        assertNull(service().sources("  ").campaign());

        verify(sourceApi, never()).campaign(any());
    }

    @Test
    void validCmpReturnsTheCampaign() {
        stubLists();
        when(sourceApi.campaign("open-day-2027"))
                .thenReturn(new SourceApi.CampaignDto("OPEN-DAY-2027", "Open Day 2027"));

        SourceApi.CampaignDto campaign = service().sources("open-day-2027").campaign();

        assertNotNull(campaign);
        assertEquals("OPEN-DAY-2027", campaign.code());
    }

    // A wrong or switched-off code is not an error: the form just ignores it.
    @Test
    void unknownCmpGivesNullCampaign() {
        stubLists();
        when(sourceApi.campaign("NOPE")).thenReturn(null);

        assertNull(service().sources("NOPE").campaign());
    }

    @Test
    void everyAgreedSourceHasAReadableName() {
        assertEquals("Web portal", SourceService.label("WEB"));
        assertEquals("Social media", SourceService.label("SOCIAL_MEDIA"));
        assertEquals("Event", SourceService.label("EVENT"));
        assertEquals("Walk-in", SourceService.label("WALK_IN"));
        assertEquals("Telephone", SourceService.label("TELEPHONE"));
        assertEquals("Campaign", SourceService.label("CAMPAIGN"));
    }

    @Test
    void unknownSourceFallsBackToItsCode() {
        assertEquals("NEW SOURCE", SourceService.label("NEW_SOURCE"));
    }
}