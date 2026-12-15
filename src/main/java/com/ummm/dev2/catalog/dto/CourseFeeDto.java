package com.ummm.dev2.catalog.dto;

import java.math.BigDecimal;

/**
 * Programme fee item fetched live from IIT.
 * Callers: CourseController, CourseApiImpl (via IitClient). FR-PAY-04.
 */
public record CourseFeeDto(
        String feeType,
        String currency,
        BigDecimal amount,
        String description
) {}
