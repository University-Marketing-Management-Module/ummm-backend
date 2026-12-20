package com.ummm.dev1.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RoleCreateRequest(
        @NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]{2,49}", message = "must be upper case letters, digits or _ (3 to 50 characters)") String code,
        @NotBlank @Size(max = 100) String name,
        @NotNull List<String> permissions) {}