package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.enums.FlagStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of PATCH /flags/{id}. ENQ-11.
 * decision must be KEPT_SEPARATE or LINKED (OPEN is rejected by the service).
 * Example: {"decision": "LINKED", "note": "Same family, one phone"}
 */
public record FlagDecisionRequest(
        @NotNull(message = "decision is required") FlagStatus decision,
        @Size(max = 500, message = "note must be at most 500 characters") String note) {}   // optional, saved in the audit log