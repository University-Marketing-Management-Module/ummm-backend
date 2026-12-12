package com.ummm.dev1.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpVerifyRequest(@NotBlank @Pattern(regexp = "EMAIL|SMS") String channel,
                               @NotBlank String target,
                               @NotBlank String purpose,
                               @NotBlank String code) {}