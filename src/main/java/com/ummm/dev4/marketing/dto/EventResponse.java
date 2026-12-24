package com.ummm.dev4.marketing.dto;

import java.time.LocalDate;
import java.util.List;

// An event with how many people registered for it and how many really attended.
public record EventResponse(
        Long id,
        String name,
        LocalDate eventDate,
        String location,
        String description,
        List<String> programmeCodes,
        long registeredCount,
        long attendedCount
) {
}