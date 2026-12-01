package com.ummm.dev5.routing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of POST /counsellor-groups and PUT /counsellor-groups/{id}. RTE-13.
 * Every field except name is optional. On an update, a field that is left out stays unchanged,
 * and a field that is sent REPLACES the old value (e.g. "members" is the full new member list).
 */
public record GroupRequest(
        @NotBlank(message = "name is required") @Size(max = 100) String name,
        Boolean active,
        List<Long> courseGroupIds,                 // course groups this group handles
        @Valid List<CourseRef> directCourses,      // optional: courses picked directly
        @Valid List<MemberRequest> members) {}     // staff in this group