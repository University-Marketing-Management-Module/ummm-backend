package com.ummm.dev4.marketing.entity;

import jakarta.persistence.*;
import java.time.Instant;

// A person who registered for a marketing event. The person is identified by the enquiry
// reference number (kept as plain text, no link to the enquiry table: it belongs to another module).
@Entity
@Table(name = "event_participant")
public class EventParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, updatable = false)
    private Long eventId;

    @Column(name = "ref_no", nullable = false, updatable = false)
    private String refNo;

    // Staff tick this on the day when the person really came.
    @Column(name = "attended", nullable = false)
    private boolean attended;

    @Column(name = "registered_at", nullable = false, updatable = false)
    private Instant registeredAt;

    // Required by JPA.
    protected EventParticipant() {
    }

    public EventParticipant(Long eventId, String refNo) {
        this.eventId = eventId;
        this.refNo = refNo;
        this.attended = false;
    }

    @PrePersist
    protected void onCreate() {
        registeredAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public String getRefNo() { return refNo; }
    public boolean isAttended() { return attended; }
    public Instant getRegisteredAt() { return registeredAt; }

    public void setAttended(boolean attended) { this.attended = attended; }
}