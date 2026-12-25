package com.ummm.dev5.registration.entity;

import com.ummm.dev5.registration.dto.RegistrationResponse;
import jakarta.persistence.*;
import java.time.Instant;

/** A student's registration after payment. */
@Entity
@Table(name = "registration")
public class Registration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long applicationId;
    private String refNo;
    private boolean physicalDocsVerified;
    private String iitId;
    private String partnerId;
    private Instant createdAt;

    protected Registration() {} // for JPA

    public Registration(Long applicationId, String refNo) {
        this.applicationId = applicationId;
        this.refNo = refNo;
        this.createdAt = Instant.now();
    }

    // null means "leave unchanged"
    public void update(Boolean docs, String newIitId, String newPartnerId) {
        if (docs != null) physicalDocsVerified = docs;
        if (newIitId != null) iitId = newIitId;
        if (newPartnerId != null) partnerId = newPartnerId;
    }

    public Long getId() { return id; }
    public String getRefNo() { return refNo; }
    public String getIitId() { return iitId; }

    public RegistrationResponse toResponse() {
        return new RegistrationResponse(id, applicationId, refNo, physicalDocsVerified, iitId, partnerId, createdAt);
    }
}