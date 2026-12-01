package com.ummm.dev5.routing.dto;

import java.util.List;

/** A counsellor group with its course groups, direct courses and members. */
public record GroupResponse(
        Long id,
        String name,
        boolean active,
        List<CourseGroupLink> courseGroups,
        List<CourseRef> directCourses,
        List<MemberResponse> members) {}