package com.ummm.dev4.marketing.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

// A marketing event such as an open day or an education fair (FR-EVT-02).
@Entity
@Table(name = "event")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "location")
    private String location;

    @Column(name = "description")
    private String description;

    // The related programme codes, saved as one text separated by commas ("BSC-CS,BSC-IT").
    // EventService turns it into a list and back.
    @Column(name = "programme_codes")
    private String programmeCodes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Required by JPA.
    protected Event() {
    }

    public Event(String name, LocalDate eventDate) {
        this.name = name;
        this.eventDate = eventDate;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public LocalDate getEventDate() { return eventDate; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }
    public String getProgrammeCodes() { return programmeCodes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setName(String name) { this.name = name; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public void setLocation(String location) { this.location = location; }
    public void setDescription(String description) { this.description = description; }
    public void setProgrammeCodes(String programmeCodes) { this.programmeCodes = programmeCodes; }
}