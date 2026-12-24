package com.ummm.dev1.identity.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** One draft per reference number, stored as JSON text (FR-APP-06). Owner: Dev1 (identity). */
@Entity
@Table(name = "application_draft")
public class ApplicationDraft {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "ref_no", nullable = false, unique = true) private String refNo;
    @Column(name = "draft_json", nullable = false, columnDefinition = "text") private String draftJson;
    @Column(nullable = false) private boolean submitted;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    public Long getId() { return id; }
    public String getRefNo() { return refNo; }
    public void setRefNo(String refNo) { this.refNo = refNo; }
    public String getDraftJson() { return draftJson; }
    public void setDraftJson(String draftJson) { this.draftJson = draftJson; }
    public boolean isSubmitted() { return submitted; }
    public void setSubmitted(boolean submitted) { this.submitted = submitted; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}