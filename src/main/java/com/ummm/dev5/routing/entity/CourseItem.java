package com.ummm.dev5.routing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Objects;

/**
 * A course saved inside a group. Embedded (not its own table): the owning group's
 * collection table holds these columns. Two items are equal when the courseId is equal.
 */
@Embeddable
public class CourseItem {

    @Column(name = "course_id", nullable = false)
    private String courseId;

    @Column(name = "course_code")
    private String courseCode;

    @Column(name = "course_name")
    private String courseName;

    protected CourseItem() {}   // required by JPA

    public CourseItem(String courseId, String courseCode, String courseName) {
        this.courseId = courseId;
        this.courseCode = courseCode;
        this.courseName = courseName;
    }

    public String getCourseId() { return courseId; }
    public String getCourseCode() { return courseCode; }
    public String getCourseName() { return courseName; }

    @Override public boolean equals(Object o) {
        return o instanceof CourseItem c && Objects.equals(courseId, c.courseId);
    }
    @Override public int hashCode() { return Objects.hash(courseId); }
}