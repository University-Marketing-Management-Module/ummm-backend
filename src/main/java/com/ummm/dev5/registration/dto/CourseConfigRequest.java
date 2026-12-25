package com.ummm.dev5.registration.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.Map;

public record CourseConfigRequest(@NotEmpty Map<String, Object> overrides) {}