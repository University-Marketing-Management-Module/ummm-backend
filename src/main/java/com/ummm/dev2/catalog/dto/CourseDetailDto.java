package com.ummm.dev2.catalog.dto;

import java.util.List;

/**
 * Programme summary and detail returned live from IIT (never stored permanently).
 * Callers: CourseController (public portal), IitClient. FR-CFG-01, FR-PORT-01, FR-PORT-02.
 */
public record CourseDetailDto(
        String id,
        String code,
        String name,
        String level,
        String faculty,
        String duration,
        List<String> studyModes,
        List<String> branches,
        String summary,
        String entryRequirements
) {}
