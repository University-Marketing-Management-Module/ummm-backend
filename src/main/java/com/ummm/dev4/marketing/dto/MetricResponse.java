package com.ummm.dev4.marketing.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

// One saved spend and revenue row.
public record MetricResponse(Long id, LocalDate recordedOn, BigDecimal spend, BigDecimal revenue, String note) {
}