package com.ummm.dev4.marketing.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

// Staff enter what was spent and earned on a campaign or an event.
// spend and revenue may be left out (then 0), they cannot be negative. recordedOn is written as yyyy-MM-dd.
public record MetricRequest(
        @NotNull LocalDate recordedOn,
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal spend,
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal revenue,
        @Size(max = 500) String note
) {
}