package com.ummm.dev4.marketing.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

// Money entered by staff for one campaign OR one event: what was spent and what was earned (table
// performance_metric, migration V409). Several rows per campaign or event are allowed (for example one per
// month); the dashboard adds them up. Exactly one of campaignId and eventId is set (the database checks this).
@Entity
@Table(name = "performance_metric")
public class PerformanceMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", updatable = false)
    private Long campaignId;

    @Column(name = "event_id", updatable = false)
    private Long eventId;

    @Column(name = "recorded_on", nullable = false)
    private LocalDate recordedOn;

    @Column(name = "spend", nullable = false)
    private BigDecimal spend;

    @Column(name = "revenue", nullable = false)
    private BigDecimal revenue;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Required by JPA.
    protected PerformanceMetric() {
    }

    private PerformanceMetric(Long campaignId, Long eventId, LocalDate recordedOn,
                              BigDecimal spend, BigDecimal revenue, String note) {
        this.campaignId = campaignId;
        this.eventId = eventId;
        this.recordedOn = recordedOn;
        this.spend = spend;
        this.revenue = revenue;
        this.note = note;
    }

    public static PerformanceMetric forCampaign(Long campaignId, LocalDate recordedOn,
                                                BigDecimal spend, BigDecimal revenue, String note) {
        return new PerformanceMetric(campaignId, null, recordedOn, spend, revenue, note);
    }

    public static PerformanceMetric forEvent(Long eventId, LocalDate recordedOn,
                                             BigDecimal spend, BigDecimal revenue, String note) {
        return new PerformanceMetric(null, eventId, recordedOn, spend, revenue, note);
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getCampaignId() { return campaignId; }
    public Long getEventId() { return eventId; }
    public LocalDate getRecordedOn() { return recordedOn; }
    public BigDecimal getSpend() { return spend; }
    public BigDecimal getRevenue() { return revenue; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}