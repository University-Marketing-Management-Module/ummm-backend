package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.dto.MarketingDashboardResponse;
import com.ummm.dev4.marketing.dto.MarketingDashboardResponse.CampaignRow;
import com.ummm.dev4.marketing.dto.MarketingDashboardResponse.EventRow;
import com.ummm.dev4.marketing.entity.Campaign;
import com.ummm.dev4.marketing.entity.PerformanceMetric;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.dev4.marketing.repository.EventParticipantRepository;
import com.ummm.dev4.marketing.repository.EventRepository;
import com.ummm.dev4.marketing.repository.PerformanceMetricRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

// The marketing dashboard (ST-174): spend, revenue, ROI and cost per lead per campaign, and spend, revenue,
// ROI and registrations per event. The formulas are in MarketingMetrics (docs/MARKETING_METRICS.md).
@Service
public class MarketingDashboardService {

    private final CampaignRepository campaignRepository;
    private final EventRepository eventRepository;
    private final EventParticipantRepository participantRepository;
    private final PerformanceMetricRepository metricRepository;
    private final boolean demoLeads;

    // demoLeads: DEMO SWITCH, off by default. Start the app with --ummm.marketing.demo-leads=true to show made-up
    // lead numbers until DEV02 can count enquiries per campaign. Never put it in a config file.
    public MarketingDashboardService(CampaignRepository campaignRepository,
                                     EventRepository eventRepository,
                                     EventParticipantRepository participantRepository,
                                     PerformanceMetricRepository metricRepository,
                                     @Value("${ummm.marketing.demo-leads:false}") boolean demoLeads) {
        this.campaignRepository = campaignRepository;
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
        this.metricRepository = metricRepository;
        this.demoLeads = demoLeads;
    }

    @Transactional(readOnly = true)
    public MarketingDashboardResponse marketing() {
        Map<Long, Totals> campaignTotals = totals(metricRepository.findByCampaignIdIsNotNull(),
                PerformanceMetric::getCampaignId);
        Map<Long, Totals> eventTotals = totals(metricRepository.findByEventIdIsNotNull(),
                PerformanceMetric::getEventId);
        List<Campaign> allCampaigns = campaignRepository.findAllByOrderByIdDesc();
        Map<String, Long> leads = leadsPerCampaign(allCampaigns);

        List<CampaignRow> campaigns = allCampaigns.stream()
                .map(c -> {
                    Totals t = campaignTotals.getOrDefault(c.getId(), Totals.NONE);
                    Long campaignLeads = leads.get(c.getCode());
                    return new CampaignRow(c.getId(), c.getCode(), c.getName(), c.isActive(),
                            t.spend(), t.revenue(),
                            MarketingMetrics.roi(t.revenue(), t.spend()),
                            campaignLeads,
                            campaignLeads == null ? null : MarketingMetrics.costPerLead(t.spend(), campaignLeads));
                })
                .toList();

        List<EventRow> events = eventRepository.findAllByOrderByEventDateDescIdDesc().stream()
                .map(e -> {
                    Totals t = eventTotals.getOrDefault(e.getId(), Totals.NONE);
                    return new EventRow(e.getId(), e.getName(), e.getEventDate(),
                            t.spend(), t.revenue(),
                            MarketingMetrics.roi(t.revenue(), t.spend()),
                            participantRepository.countByEventId(e.getId()),
                            participantRepository.countByEventIdAndAttendedTrue(e.getId()));
                })
                .toList();

        return new MarketingDashboardResponse(campaigns, events, demoLeads);
    }

    // Enquiries per campaign code. The enquiry module (DEV02) cannot count enquiries per campaign yet:
    // EnquiryApi.statistics() only groups by source, programme, entry path and status, and the enquiry does not
    // store the campaign code. So without the demo switch this is empty and leads / costPerLead stay null ("-").
    // TODO(DEV02): fill this from EnquiryApi.statistics("campaign") when it exists, then remove the demo switch.
    private Map<String, Long> leadsPerCampaign(List<Campaign> campaigns) {
        Map<String, Long> result = new HashMap<>();
        if (demoLeads) {
            for (Campaign c : campaigns) {
                result.put(c.getCode(), demoLeadsFor(c.getId()));
            }
        }
        return result;
    }

    // DEMO ONLY: a made-up but steady number (20, 25, ... 50) for each campaign id.
    static long demoLeadsFor(Long campaignId) {
        return 20 + (campaignId % 7) * 5;
    }

    // Adds up all rows of each campaign (or event).
    private static Map<Long, Totals> totals(List<PerformanceMetric> rows, Function<PerformanceMetric, Long> owner) {
        Map<Long, Totals> result = new HashMap<>();
        for (PerformanceMetric row : rows) {
            result.merge(owner.apply(row), new Totals(row.getSpend(), row.getRevenue()), Totals::plus);
        }
        return result;
    }

    // Spend and revenue added together.
    private record Totals(BigDecimal spend, BigDecimal revenue) {
        static final Totals NONE = new Totals(BigDecimal.ZERO, BigDecimal.ZERO);

        Totals plus(Totals other) {
            return new Totals(spend.add(other.spend), revenue.add(other.revenue));
        }
    }
}