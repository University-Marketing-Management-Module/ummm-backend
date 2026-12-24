package com.ummm.dev4.marketing.repository;

import com.ummm.dev4.marketing.entity.PerformanceMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Database operations for the spend and revenue rows.
@Repository
public interface PerformanceMetricRepository extends JpaRepository<PerformanceMetric, Long> {

    // Latest first.
    List<PerformanceMetric> findByCampaignIdOrderByRecordedOnDescIdDesc(Long campaignId);

    List<PerformanceMetric> findByEventIdOrderByRecordedOnDescIdDesc(Long eventId);

    // All rows of campaigns / of events, for the dashboard totals.
    List<PerformanceMetric> findByCampaignIdIsNotNull();

    List<PerformanceMetric> findByEventIdIsNotNull();
}