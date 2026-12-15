package com.ummm.dev2.catalog.dto;

/**
 * Required or optional document definition for a programme, fetched live from IIT.
 * Callers: CourseController, CourseApiImpl (via IitClient). FR-APP-07.
 */
public record CourseDocumentDto(
        String code,
        String name,
        boolean mandatory,
        String description
) {}
