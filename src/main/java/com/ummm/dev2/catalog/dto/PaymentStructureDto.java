package com.ummm.dev2.catalog.dto;

/**
 * Payment structure option for a programme, fetched live from IIT.
 * Callers: CourseController, CourseApiImpl (via IitClient). FR-PAY-04.
 */
public record PaymentStructureDto(
        String id,
        String name,
        int installments,
        String scheduleSummary
) {}
