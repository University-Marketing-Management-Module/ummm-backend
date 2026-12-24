package com.ummm.dev1.identity.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** One OTP that was sent. The code itself is only stored as a BCrypt hash. Owner: Dev1 (identity). */
@Entity
@Table(name = "otp_record")
public class OtpRecord {
    public static final String PENDING = "PENDING";
    public static final String VERIFIED = "VERIFIED";
    public static final String SUPERSEDED = "SUPERSEDED";
    public static final String LOCKED = "LOCKED";
    public static final String EXPIRED = "EXPIRED";
    public static final String CANCELLED = "CANCELLED";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String channel;
    @Column(nullable = false) private String target;
    @Column(nullable = false) private String purpose;
    @Column(name = "code_hash", nullable = false) private String codeHash;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(nullable = false) private int attempts;
    @Column(nullable = false) private String status = PENDING;

    public Long getId() { return id; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getCodeHash() { return codeHash; }
    public void setCodeHash(String codeHash) { this.codeHash = codeHash; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}