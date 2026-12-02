package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.entity.CourseItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A course picked from the catalogue: {"courseId":"C1","courseCode":"CS101","courseName":"Intro to Computing"}. */
public record CourseRef(
        @NotBlank(message = "courseId is required") @Size(max = 50) String courseId,
        @Size(max = 50) String courseCode,
        @Size(max = 200) String courseName) {

    public static CourseRef from(CourseItem i) {
        return new CourseRef(i.getCourseId(), i.getCourseCode(), i.getCourseName());
    }

    /** Converts to entities and drops repeated courseIds, so a course is never added twice to one group. */
    public static List<CourseItem> toItems(List<CourseRef> refs) {
        Map<String, CourseItem> unique = new LinkedHashMap<>();
        for (CourseRef r : refs) {
            String id = r.courseId().trim();
            unique.putIfAbsent(id, new CourseItem(id, blankToNull(r.courseCode()), blankToNull(r.courseName())));
        }
        return new ArrayList<>(unique.values());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}