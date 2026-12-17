package com.ummm.dev1.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RoleUpdateRequest(@NotBlank @Size(max = 100) String name, @NotNull List<String> permissions) {}