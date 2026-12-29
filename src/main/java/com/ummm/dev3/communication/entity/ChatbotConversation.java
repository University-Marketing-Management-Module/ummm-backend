package com.ummm.dev3.communication.entity;

import com.ummm.dev3.communication.dto.ChatEntry;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A visitor's chat with the FAQ bot (FR-COM-08, 09). */
@Entity
@Table(name = "chatbot_conversation")
public class ChatbotConversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false, unique = true, length = 100)
    private String sessionId = UUID.randomUUID().toString();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<ChatEntry> messages = new ArrayList<>();

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "handover_requested", nullable = false)
    private boolean handoverRequested;

    @Column(name = "handover_reason", columnDefinition = "TEXT")
    private String handoverReason;

    @Column(name = "ref_no", length = 40)
    private String refNo;

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt = OffsetDateTime.now();

    @Column(name = "last_message_at", nullable = false)
    private OffsetDateTime lastMessageAt = OffsetDateTime.now();

    public String getSessionId() { return sessionId; }
    public List<ChatEntry> getMessages() { return messages; }
    public String getStatus() { return status; }
    public boolean isHandoverRequested() { return handoverRequested; }
    public String getHandoverReason() { return handoverReason; }
    public String getRefNo() { return refNo; }
    public void setRefNo(String refNo) { this.refNo = refNo; }
    public OffsetDateTime getStartedAt() { return startedAt; }
    public OffsetDateTime getLastMessageAt() { return lastMessageAt; }

    public void add(String sender, String text) {
        List<ChatEntry> updated = new ArrayList<>(messages);
        lastMessageAt = OffsetDateTime.now();
        updated.add(new ChatEntry(sender, text, lastMessageAt.toString()));
        messages = updated;
    }

    public void handOver(String reason) {
        if (!handoverRequested) {
            handoverRequested = true;
            handoverReason = reason;
            status = "HANDED_OVER";
        }
    }
}
