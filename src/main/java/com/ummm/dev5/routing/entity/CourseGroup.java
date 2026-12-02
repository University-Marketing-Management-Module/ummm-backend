package com.ummm.dev5.routing.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

/** A named set of courses, e.g. "Computing". Used by CourseGroupService and (later) auto-assignment. */
@Entity
@Table(name = "course_group")
public class CourseGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    // Stored in table course_group_course. BatchSize loads many groups' courses in few queries.
    @ElementCollection
    @CollectionTable(name = "course_group_course", joinColumns = @JoinColumn(name = "course_group_id"))
    @BatchSize(size = 50)
    private List<CourseItem> courses = new ArrayList<>();

    public Long getId() { return id; }
    public String getName() { return name; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<CourseItem> getCourses() { return courses; }   // modify this list to change the courses

    public void setName(String name) { this.name = name; }
    public void setActive(boolean active) { this.active = active; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}