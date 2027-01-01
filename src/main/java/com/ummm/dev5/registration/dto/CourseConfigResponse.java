package com.ummm.dev5.registration.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

public record CourseConfigResponse(String courseId, String courseName,
                                   JsonNode overrides, Instant lastUpdated) {}