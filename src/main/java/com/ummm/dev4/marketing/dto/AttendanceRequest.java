package com.ummm.dev4.marketing.dto;

import jakarta.validation.constraints.NotNull;

// Marks a participant as attended (true) or not attended (false).
public record AttendanceRequest(@NotNull Boolean attended) {
}