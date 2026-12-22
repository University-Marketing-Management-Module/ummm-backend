package com.ummm.dev2.catalog.dto;

/**
 * Programme intake option fetched live from IIT.
 * Callers: CourseController, CourseApiImpl (via IitClient). FR-PORT-02, FR-APP-07.
 */
public record CourseIntakeDto(
        String id,
        String label,
        int year,
        String startDate,
        String applicationDeadline,
        boolean open
) {}
