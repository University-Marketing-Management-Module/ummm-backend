package com.ummm.dev1.identity.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Links an enquiry reference number to the applicant's login account. Owner: Dev1 (identity). */
@Entity
@Table(name = "applicant_account")
public class ApplicantAccount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "ref_no", nullable = false, unique = true) private String refNo;
    @Column(name = "user_account_id", nullable = false) private Long userAccountId;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getRefNo() { return refNo; }
    public void setRefNo(String refNo) { this.refNo = refNo; }
    public Long getUserAccountId() { return userAccountId; }
    public void setUserAccountId(Long userAccountId) { this.userAccountId = userAccountId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}