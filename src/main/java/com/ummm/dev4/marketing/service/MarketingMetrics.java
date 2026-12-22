package com.ummm.dev4.marketing.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

// The marketing formulas (see docs/MARKETING_METRICS.md).
// Money uses BigDecimal. Results have 2 decimals, rounded half up.
// When the divisor is zero the result is null, meaning "not available" (the dashboard shows "-").
public final class MarketingMetrics {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private MarketingMetrics() {
    }

    // Cost per lead = spend / leads
    public static BigDecimal costPerLead(BigDecimal spend, long leads) {
        Objects.requireNonNull(spend, "spend");
        if (leads <= 0) {
            return null;
        }
        return spend.divide(BigDecimal.valueOf(leads), 2, RoundingMode.HALF_UP);
    }

    // Conversion rate (%) = converted / base * 100
    // Enquiry to application: base = enquiries, converted = applications.
    // Application to student: base = applications, converted = students.
    public static BigDecimal conversionRate(long base, long converted) {
        if (base <= 0) {
            return null;
        }
        return BigDecimal.valueOf(converted).multiply(HUNDRED)
                .divide(BigDecimal.valueOf(base), 2, RoundingMode.HALF_UP);
    }

    // ROI (%) = (revenue - spend) / spend * 100
    public static BigDecimal roi(BigDecimal revenue, BigDecimal spend) {
        Objects.requireNonNull(revenue, "revenue");
        Objects.requireNonNull(spend, "spend");
        if (spend.signum() <= 0) {
            return null;
        }
        return revenue.subtract(spend).multiply(HUNDRED)
                .divide(spend, 2, RoundingMode.HALF_UP);
    }
}