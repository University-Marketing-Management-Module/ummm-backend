package com.ummm.dev5.registration.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "config_snapshot")
public class ConfigSnapshot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String courseId;
    private String courseName;
    private String overrides;
    private String updatedBy;
    private Instant updatedAt;

    protected ConfigSnapshot() {} // for JPA

    public ConfigSnapshot(String courseId) {
        this.courseId = courseId;
    }

    // Replaces the overrides and records who and when
    public void change(String name, String json, String actor) {
        courseName = name;
        overrides = json;
        updatedBy = actor;
        updatedAt = Instant.now();
    }

    public String getCourseId() { return courseId; }
    public String getCourseName() { return courseName; }
    public String getOverrides() { return overrides; }
    public Instant getUpdatedAt() { return updatedAt; }
}