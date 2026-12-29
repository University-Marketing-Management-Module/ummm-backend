package com.ummm.dev3.communication.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Waiting period for one kind of reminder (FR-COM-02, 04). */
@Entity
@Table(name = "reminder_rule")
public class ReminderRule {

    @Id
    @Column(length = 20)
    private String code;

    @Column(name = "waiting_days", nullable = false)
    private int waitingDays;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    public ReminderRule() {
    }

    public ReminderRule(String code, int waitingDays, boolean enabled) {
        this.code = code;
        this.waitingDays = waitingDays;
        this.enabled = enabled;
    }

    public String getCode() { return code; }
    public int getWaitingDays() { return waitingDays; }
    public boolean isEnabled() { return enabled; }

    public void change(int waitingDays, boolean enabled) {
        this.waitingDays = waitingDays;
        this.enabled = enabled;
        this.updatedAt = OffsetDateTime.now();
    }
}
