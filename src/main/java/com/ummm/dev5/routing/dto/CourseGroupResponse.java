package com.ummm.dev5.routing.dto;

import java.util.List;

/** A course group with its courses. */
public record CourseGroupResponse(Long id, String name, boolean active, List<CourseRef> courses) {}