package com.ummm.dev3.communication.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** What one enquiry is waiting for and when it was last reminded. */
@Entity
@Table(name = "reminder_tracking")
public class ReminderTracking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ref_no", nullable = false, length = 40)
    private String refNo;

    @Column(nullable = false, length = 20)
    private String type;

    @Column(name = "waiting_since", nullable = false)
    private Instant waitingSince;

    @Column(name = "last_sent_at")
    private Instant lastSentAt;

    @Column(name = "sent_count", nullable = false)
    private int sentCount;

    @Column(nullable = false)
    private boolean closed;

    public ReminderTracking() {
    }

    public ReminderTracking(String refNo, String type, Instant waitingSince) {
        this.refNo = refNo;
        this.type = type;
        this.waitingSince = waitingSince;
    }

    public String getRefNo() { return refNo; }
    public String getType() { return type; }
    public Instant getWaitingSince() { return waitingSince; }
    public Instant getLastSentAt() { return lastSentAt; }
    public int getSentCount() { return sentCount; }
    public boolean isClosed() { return closed; }

    public void markSent(Instant at) {
        this.lastSentAt = at;
        this.sentCount++;
    }

    public void close() {
        this.closed = true;
    }
}
