package com.ummm.dev4.marketing.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

// Tests the cost per lead, conversion rate and ROI formulas.
class MarketingMetricsTest {

    // 1000 spent for 4 leads = 250.00 each.
    @Test
    void costPerLead() {
        assertEquals(new BigDecimal("250.00"),
                MarketingMetrics.costPerLead(new BigDecimal("1000"), 4));
        assertEquals(new BigDecimal("333.33"),
                MarketingMetrics.costPerLead(new BigDecimal("1000"), 3));
    }

    // No leads: the cost per lead is not available.
    @Test
    void costPerLeadWithoutLeadsIsNull() {
        assertNull(MarketingMetrics.costPerLead(new BigDecimal("1000"), 0));
    }

    // 50 applications from 200 enquiries = 25.00 %.
    @Test
    void conversionRate() {
        assertEquals(new BigDecimal("25.00"), MarketingMetrics.conversionRate(200, 50));
        assertEquals(new BigDecimal("33.33"), MarketingMetrics.conversionRate(3, 1));
        assertEquals(new BigDecimal("0.00"), MarketingMetrics.conversionRate(10, 0));
    }

    // Nothing to convert from: the rate is not available.
    @Test
    void conversionRateWithoutBaseIsNull() {
        assertNull(MarketingMetrics.conversionRate(0, 0));
    }

    // Earned 1500 on 1000 spent = 50.00 %; earned 500 on 1000 spent = -50.00 %.
    @Test
    void roi() {
        assertEquals(new BigDecimal("50.00"),
                MarketingMetrics.roi(new BigDecimal("1500"), new BigDecimal("1000")));
        assertEquals(new BigDecimal("-50.00"),
                MarketingMetrics.roi(new BigDecimal("500"), new BigDecimal("1000")));
    }

    // No spend: the ROI is not available.
    @Test
    void roiWithoutSpendIsNull() {
        assertNull(MarketingMetrics.roi(new BigDecimal("500"), BigDecimal.ZERO));
    }
}