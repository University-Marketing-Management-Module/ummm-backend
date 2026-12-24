package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.dto.MetricRequest;
import com.ummm.dev4.marketing.dto.MetricResponse;
import com.ummm.dev4.marketing.entity.PerformanceMetric;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.dev4.marketing.repository.EventRepository;
import com.ummm.dev4.marketing.repository.PerformanceMetricRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

// Spend and revenue entered by staff for a campaign or an event. These are the money inputs of
// cost per lead and ROI (ST-174). There is no edit or delete: a mistake is corrected with a new row.
@Service
public class MetricService {

    private final PerformanceMetricRepository metricRepository;
    private final CampaignRepository campaignRepository;
    private final EventRepository eventRepository;
    private final AuditApi auditApi;

    public MetricService(PerformanceMetricRepository metricRepository,
                         CampaignRepository campaignRepository,
                         EventRepository eventRepository,
                         AuditApi auditApi) {
        this.metricRepository = metricRepository;
        this.campaignRepository = campaignRepository;
        this.eventRepository = eventRepository;
        this.auditApi = auditApi;
    }

    @Transactional(readOnly = true)
    public List<MetricResponse> campaignMetrics(Long campaignId) {
        requireCampaign(campaignId);
        return metricRepository.findByCampaignIdOrderByRecordedOnDescIdDesc(campaignId).stream()
                .map(MetricService::toResponse)
                .toList();
    }

    @Transactional
    public MetricResponse addCampaignMetric(Long campaignId, MetricRequest request, String actor) {
        String code = requireCampaign(campaignId);
        PerformanceMetric metric = PerformanceMetric.forCampaign(campaignId, request.recordedOn(),
                money(request.spend()), money(request.revenue()), clean(request.note()));
        metricRepository.save(metric);

        auditApi.log(actor, "CAMPAIGN_METRIC_ADDED", "CAMPAIGN", code,
                "Spend " + metric.getSpend() + ", revenue " + metric.getRevenue());
        return toResponse(metric);
    }

    @Transactional(readOnly = true)
    public List<MetricResponse> eventMetrics(Long eventId) {
        requireEvent(eventId);
        return metricRepository.findByEventIdOrderByRecordedOnDescIdDesc(eventId).stream()
                .map(MetricService::toResponse)
                .toList();
    }

    @Transactional
    public MetricResponse addEventMetric(Long eventId, MetricRequest request, String actor) {
        requireEvent(eventId);
        PerformanceMetric metric = PerformanceMetric.forEvent(eventId, request.recordedOn(),
                money(request.spend()), money(request.revenue()), clean(request.note()));
        metricRepository.save(metric);

        auditApi.log(actor, "EVENT_METRIC_ADDED", "EVENT", String.valueOf(eventId),
                "Spend " + metric.getSpend() + ", revenue " + metric.getRevenue());
        return toResponse(metric);
    }

    // Returns the campaign code (used in the audit log). 404 when the campaign does not exist.
    private String requireCampaign(Long id) {
        return campaignRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."))
                .getCode();
    }

    private void requireEvent(Long id) {
        if (!eventRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found.");
        }
    }

    // A missing amount means 0.
    private static BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static MetricResponse toResponse(PerformanceMetric m) {
        return new MetricResponse(m.getId(), m.getRecordedOn(), m.getSpend(), m.getRevenue(), m.getNote());
    }
}