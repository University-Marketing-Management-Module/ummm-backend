package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.dto.MarketingDashboardResponse;
import com.ummm.dev4.marketing.dto.MarketingDashboardResponse.CampaignRow;
import com.ummm.dev4.marketing.dto.MarketingDashboardResponse.EventRow;
import com.ummm.dev4.marketing.entity.Campaign;
import com.ummm.dev4.marketing.entity.Event;
import com.ummm.dev4.marketing.entity.PerformanceMetric;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.dev4.marketing.repository.EventParticipantRepository;
import com.ummm.dev4.marketing.repository.EventRepository;
import com.ummm.dev4.marketing.repository.PerformanceMetricRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Tests the dashboard numbers: totals, ROI, and "not available" values.
@ExtendWith(MockitoExtension.class)
class MarketingDashboardServiceTest {

    private static final LocalDate DAY = LocalDate.of(2027, 2, 1);

    @Mock private CampaignRepository campaignRepository;
    @Mock private EventRepository eventRepository;
    @Mock private EventParticipantRepository participantRepository;
    @Mock private PerformanceMetricRepository metricRepository;

    private MarketingDashboardService service() {
        return service(false);
    }

    private MarketingDashboardService service(boolean demoLeads) {
        return new MarketingDashboardService(campaignRepository, eventRepository, participantRepository,
                metricRepository, demoLeads);
    }

    private static Campaign campaign(long id, String code, String name) {
        Campaign c = new Campaign(code, name);
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    private static Event event(long id, String name) {
        Event e = new Event(name, DAY);
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    // Every call of the dashboard reads these four lists.
    private void stub(List<Campaign> campaigns, List<PerformanceMetric> campaignRows,
                      List<Event> events, List<PerformanceMetric> eventRows) {
        when(campaignRepository.findAllByOrderByIdDesc()).thenReturn(campaigns);
        when(metricRepository.findByCampaignIdIsNotNull()).thenReturn(campaignRows);
        when(eventRepository.findAllByOrderByEventDateDescIdDesc()).thenReturn(events);
        when(metricRepository.findByEventIdIsNotNull()).thenReturn(eventRows);
    }

    // Several rows of one campaign are added up. (1500 - 1000) / 1000 * 100 = 50.00
    @Test
    void campaignRowsAreAddedUpAndRoiIsWorkedOut() {
        stub(List.of(campaign(1L, "OPEN-DAY-2027", "Open Day")),
                List.of(PerformanceMetric.forCampaign(1L, DAY, money("400.00"), money("800.00"), null),
                        PerformanceMetric.forCampaign(1L, DAY, money("600.00"), money("700.00"), null)),
                List.of(), List.of());

        CampaignRow row = service().marketing().campaigns().get(0);

        assertEquals("OPEN-DAY-2027", row.code());
        assertEquals(0, money("1000.00").compareTo(row.spend()));
        assertEquals(0, money("1500.00").compareTo(row.revenue()));
        assertEquals(money("50.00"), row.roi());
    }

    @Test
    void losingCampaignHasNegativeRoi() {
        stub(List.of(campaign(1L, "FB-AD-01", "Facebook")),
                List.of(PerformanceMetric.forCampaign(1L, DAY, money("1000.00"), money("500.00"), null)),
                List.of(), List.of());

        assertEquals(money("-50.00"), service().marketing().campaigns().get(0).roi());
    }

    // Nothing entered yet: zero money, and ROI is "not available" (null), not an error.
    @Test
    void campaignWithoutRowsHasZeroMoneyAndNoRoi() {
        stub(List.of(campaign(1L, "NEW-CMP", "New")), List.of(), List.of(), List.of());

        CampaignRow row = service().marketing().campaigns().get(0);

        assertEquals(0, BigDecimal.ZERO.compareTo(row.spend()));
        assertEquals(0, BigDecimal.ZERO.compareTo(row.revenue()));
        assertNull(row.roi());
    }

    // Leads cannot be counted per campaign yet (DEV02), so leads and cost per lead are null.
    @Test
    void leadsAndCostPerLeadAreNotAvailableYet() {
        stub(List.of(campaign(1L, "OPEN-DAY-2027", "Open Day")),
                List.of(PerformanceMetric.forCampaign(1L, DAY, money("1000.00"), money("0.00"), null)),
                List.of(), List.of());

        CampaignRow row = service().marketing().campaigns().get(0);

        assertNull(row.leads());
        assertNull(row.costPerLead());
    }

    // Money of one campaign never leaks into another.
    @Test
    void eachCampaignGetsOnlyItsOwnMoney() {
        stub(List.of(campaign(2L, "B-CMP", "B"), campaign(1L, "A-CMP", "A")),
                List.of(PerformanceMetric.forCampaign(1L, DAY, money("100.00"), money("0.00"), null)),
                List.of(), List.of());

        List<CampaignRow> rows = service().marketing().campaigns();

        assertEquals(0, BigDecimal.ZERO.compareTo(rows.get(0).spend()));
        assertEquals(0, money("100.00").compareTo(rows.get(1).spend()));
    }

    @Test
    void eventRowShowsMoneyAndRegistrations() {
        stub(List.of(), List.of(),
                List.of(event(7L, "Education Fair")),
                List.of(PerformanceMetric.forEvent(7L, DAY, money("200.00"), money("300.00"), null)));
        when(participantRepository.countByEventId(7L)).thenReturn(10L);
        when(participantRepository.countByEventIdAndAttendedTrue(7L)).thenReturn(6L);

        EventRow row = service().marketing().events().get(0);

        assertEquals("Education Fair", row.name());
        assertEquals(money("50.00"), row.roi());
        assertEquals(10L, row.registeredCount());
        assertEquals(6L, row.attendedCount());
    }

    @Test
    void emptySystemGivesEmptyLists() {
        stub(List.of(), List.of(), List.of(), List.of());

        MarketingDashboardResponse response = service().marketing();

        assertTrue(response.campaigns().isEmpty());
        assertTrue(response.events().isEmpty());
    }


    // Demo switch on: made-up leads appear, cost per lead is worked out from them, and the response says "demo".
    // Campaign id 1: 20 + (1 % 7) * 5 = 25 leads, cost per lead 1000 / 25 = 40.00
    @Test
    void demoSwitchShowsSampleLeadsAndCostPerLead() {
        stub(List.of(campaign(1L, "OPEN-DAY-2027", "Open Day")),
                List.of(PerformanceMetric.forCampaign(1L, DAY, money("1000.00"), money("1500.00"), null)),
                List.of(), List.of());

        MarketingDashboardResponse response = service(true).marketing();
        CampaignRow row = response.campaigns().get(0);

        assertTrue(response.leadsAreDemo());
        assertEquals(25L, row.leads());
        assertEquals(money("40.00"), row.costPerLead());
    }

    // Demo switch off (the normal case): no made-up numbers, and the response does not say "demo".
    @Test
    void withoutDemoSwitchLeadsAreNotShown() {
        stub(List.of(campaign(1L, "OPEN-DAY-2027", "Open Day")), List.of(), List.of(), List.of());

        MarketingDashboardResponse response = service().marketing();

        assertFalse(response.leadsAreDemo());
        assertNull(response.campaigns().get(0).leads());
    }
}