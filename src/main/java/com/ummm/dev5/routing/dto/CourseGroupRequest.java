package com.ummm.dev5.routing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of POST /course-groups and PUT /course-groups/{id}.
 * "active" and "courses" are optional: when left out on an update they stay unchanged.
 */
public record CourseGroupRequest(
        @NotBlank(message = "name is required") @Size(max = 100) String name,
        Boolean active,
        @Valid List<CourseRef> courses) {}