package com.ummm.dev1.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record StaffUpdateRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotNull Boolean enabled,
        @NotEmpty List<String> roles) {}