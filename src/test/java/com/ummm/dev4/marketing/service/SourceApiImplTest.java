package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.api.SourceApi;
import com.ummm.dev4.marketing.entity.Campaign;
import com.ummm.dev4.marketing.entity.Event;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.dev4.marketing.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Tests what other modules get from SourceApi.
@ExtendWith(MockitoExtension.class)
class SourceApiImplTest {

    @Mock private CampaignRepository campaignRepository;
    @Mock private EventRepository eventRepository;

    private SourceApiImpl api() {
        return new SourceApiImpl(campaignRepository, eventRepository);
    }

    @Test
    void sourcesMatchTheSharedSourceTypes() {
        assertEquals(
                List.of("WEB", "SOCIAL_MEDIA", "EVENT", "WALK_IN", "TELEPHONE", "CAMPAIGN"),
                api().sources());
    }

    // The events come from the database (already sorted, latest date first).
    @Test
    void eventsReturnsTheSavedEvents() {
        when(eventRepository.findAllByOrderByEventDateDescIdDesc()).thenReturn(List.of(
                new Event("Education Fair", LocalDate.of(2027, 3, 1)),
                new Event("Open Day", LocalDate.of(2027, 1, 15))));

        List<SourceApi.EventDto> events = api().events();

        assertEquals(2, events.size());
        assertEquals("Education Fair", events.get(0).name());
        assertEquals("Open Day", events.get(1).name());
    }

    @Test
    void eventsIsEmptyWhenNoEventExists() {
        when(eventRepository.findAllByOrderByEventDateDescIdDesc()).thenReturn(List.of());

        assertTrue(api().events().isEmpty());
    }

    // The enquiry form gets the active campaigns from the database (already sorted A to Z).
    @Test
    void campaignsReturnsTheActiveCampaigns() {
        when(campaignRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(
                new Campaign("A-1", "Alpha"), new Campaign("B-2", "Beta")));

        List<SourceApi.CampaignDto> campaigns = api().campaigns();

        assertEquals(2, campaigns.size());
        assertEquals("A-1", campaigns.get(0).code());
        assertEquals("Beta", campaigns.get(1).name());
    }

    // The link may be lower case and have spaces; the database lookup uses the clean code.
    @Test
    void activeCampaignIsFoundIgnoringCase() {
        when(campaignRepository.findByCode("OPEN-DAY-2027"))
                .thenReturn(Optional.of(new Campaign("OPEN-DAY-2027", "Open Day")));

        SourceApi.CampaignDto campaign = api().campaign(" open-day-2027 ");

        assertNotNull(campaign);
        assertEquals("OPEN-DAY-2027", campaign.code());
        assertEquals("Open Day", campaign.name());
    }

    // A campaign that staff switched off is treated as unknown.
    @Test
    void inactiveCampaignReturnsNull() {
        Campaign off = new Campaign("OLD-CMP", "Old");
        off.setActive(false);
        when(campaignRepository.findByCode("OLD-CMP")).thenReturn(Optional.of(off));

        assertNull(api().campaign("OLD-CMP"));
    }

    @Test
    void unknownCampaignReturnsNull() {
        when(campaignRepository.findByCode("NOPE")).thenReturn(Optional.empty());

        assertNull(api().campaign("NOPE"));
    }

    // A bad or missing code never reaches the database.
    @Test
    void invalidOrMissingCodeReturnsNullWithoutDatabaseCall() {
        assertNull(api().campaign(null));
        assertNull(api().campaign("  "));
        assertNull(api().campaign("A B"));

        verifyNoInteractions(campaignRepository);
    }
}