package com.ummm.dev1.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(@NotBlank @Email String email, @NotBlank String newPassword, @NotBlank String otpToken) {}