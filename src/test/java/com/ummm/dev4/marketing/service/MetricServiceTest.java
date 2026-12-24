package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.dto.MetricRequest;
import com.ummm.dev4.marketing.dto.MetricResponse;
import com.ummm.dev4.marketing.entity.Campaign;
import com.ummm.dev4.marketing.entity.PerformanceMetric;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.dev4.marketing.repository.EventRepository;
import com.ummm.dev4.marketing.repository.PerformanceMetricRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Tests entering spend and revenue for a campaign or an event.
@ExtendWith(MockitoExtension.class)
class MetricServiceTest {

    private static final LocalDate DAY = LocalDate.of(2027, 2, 1);

    @Mock private PerformanceMetricRepository metricRepository;
    @Mock private CampaignRepository campaignRepository;
    @Mock private EventRepository eventRepository;
    @Mock private AuditApi auditApi;

    private MetricService service() {
        return new MetricService(metricRepository, campaignRepository, eventRepository, auditApi);
    }

    @Test
    void campaignMetricIsSavedForThatCampaignAndAudited() {
        when(campaignRepository.findById(3L)).thenReturn(Optional.of(new Campaign("OPEN-DAY-2027", "Open Day")));

        MetricResponse response = service().addCampaignMetric(3L,
                new MetricRequest(DAY, new BigDecimal("1000.00"), new BigDecimal("1500.00"), "  Facebook ads "),
                "staff1");

        ArgumentCaptor<PerformanceMetric> saved = ArgumentCaptor.forClass(PerformanceMetric.class);
        verify(metricRepository).save(saved.capture());
        assertEquals(3L, saved.getValue().getCampaignId());
        assertNull(saved.getValue().getEventId());
        assertEquals(DAY, saved.getValue().getRecordedOn());
        assertEquals("Facebook ads", saved.getValue().getNote());
        assertEquals(new BigDecimal("1000.00"), response.spend());
        assertEquals(new BigDecimal("1500.00"), response.revenue());
        verify(auditApi).log(eq("staff1"), eq("CAMPAIGN_METRIC_ADDED"), eq("CAMPAIGN"), eq("OPEN-DAY-2027"), anyString());
    }

    // Staff may enter only the spend: the missing revenue is 0.
    @Test
    void missingAmountsBecomeZero() {
        when(campaignRepository.findById(3L)).thenReturn(Optional.of(new Campaign("OPEN-DAY-2027", "Open Day")));

        MetricResponse response = service().addCampaignMetric(3L,
                new MetricRequest(DAY, new BigDecimal("250.00"), null, null), "staff1");

        assertEquals(new BigDecimal("250.00"), response.spend());
        assertEquals(BigDecimal.ZERO, response.revenue());
        assertNull(response.note());
    }

    @Test
    void metricForUnknownCampaignIs404() {
        when(campaignRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().addCampaignMetric(9L, new MetricRequest(DAY, BigDecimal.ONE, null, null), "staff1"));

        assertEquals(404, e.getStatusCode().value());
        verify(metricRepository, never()).save(any());
    }

    @Test
    void eventMetricIsSavedForThatEventAndAudited() {
        when(eventRepository.existsById(4L)).thenReturn(true);

        service().addEventMetric(4L, new MetricRequest(DAY, new BigDecimal("500.00"), null, null), "staff1");

        ArgumentCaptor<PerformanceMetric> saved = ArgumentCaptor.forClass(PerformanceMetric.class);
        verify(metricRepository).save(saved.capture());
        assertEquals(4L, saved.getValue().getEventId());
        assertNull(saved.getValue().getCampaignId());
        verify(auditApi).log(eq("staff1"), eq("EVENT_METRIC_ADDED"), eq("EVENT"), eq("4"), anyString());
    }

    @Test
    void metricForUnknownEventIs404() {
        when(eventRepository.existsById(9L)).thenReturn(false);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().addEventMetric(9L, new MetricRequest(DAY, BigDecimal.ONE, null, null), "staff1"));

        assertEquals(404, e.getStatusCode().value());
        verify(metricRepository, never()).save(any());
    }

    @Test
    void listingMetricsOfUnknownCampaignIs404() {
        when(campaignRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service().campaignMetrics(9L));

        assertEquals(404, e.getStatusCode().value());
    }
}