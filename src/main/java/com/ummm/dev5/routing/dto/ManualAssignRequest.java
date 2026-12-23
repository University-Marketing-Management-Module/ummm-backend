package com.ummm.dev5.routing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /assignments/{refNo}. RTE-03.
 * Both fields are mandatory: the Marketing Head must say WHO gets the enquiry and WHY.
 * Example: {"counsellorId": 102, "reason": "Counsellor A is on leave"}
 */
public record ManualAssignRequest(
        @NotNull(message = "counsellorId is required") Long counsellorId,
        @NotBlank(message = "reason is required")
        @Size(max = 500, message = "reason must be at most 500 characters") String reason) {}