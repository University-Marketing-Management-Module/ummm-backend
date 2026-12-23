package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.enums.RejectionEntityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /rejections. RTE-09. */
public record RejectionRequest(
        @NotNull(message = "entityType is required") RejectionEntityType entityType,
        @NotBlank(message = "refNo is required") @Size(max = 50) String refNo,
        @NotBlank(message = "reason is required") @Size(max = 500) String reason) {}