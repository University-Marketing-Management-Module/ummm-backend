package com.ummm.dev5.routing.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

/**
 * A group of counsellors. It handles the courses of its linked course groups,
 * plus optional directly selected courses. RTE-13.
 */
@Entity
@Table(name = "counsellor_group")
public class CounsellorGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    // Inactive groups are skipped by auto-assignment
    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    // Ids of linked course groups (table counsellor_group_course_group)
    @ElementCollection
    @CollectionTable(name = "counsellor_group_course_group", joinColumns = @JoinColumn(name = "counsellor_group_id"))
    @Column(name = "course_group_id")
    @BatchSize(size = 50)
    private Set<Long> courseGroupIds = new LinkedHashSet<>();

    // Optional courses selected directly (table counsellor_group_course)
    @ElementCollection
    @CollectionTable(name = "counsellor_group_course", joinColumns = @JoinColumn(name = "counsellor_group_id"))
    @BatchSize(size = 50)
    private List<CourseItem> directCourses = new ArrayList<>();

    public Long getId() { return id; }
    public String getName() { return name; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Set<Long> getCourseGroupIds() { return courseGroupIds; }
    public List<CourseItem> getDirectCourses() { return directCourses; }

    public void setName(String name) { this.name = name; }
    public void setActive(boolean active) { this.active = active; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}