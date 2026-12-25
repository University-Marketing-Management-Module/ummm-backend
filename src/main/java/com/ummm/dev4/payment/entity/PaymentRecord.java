package com.ummm.dev4.payment.entity;

import com.ummm.shared.enums.PaymentStatus;
import jakarta.persistence.*;

import java.time.Instant;

// The payment of one application (table payment_status, migration V410): the option the applicant chose
// and whether the registration fee is paid. One row per application.
@Entity
@Table(name = "payment_status")
public class PaymentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    // FULL or INSTALMENT.
    @Column(name = "payment_option", nullable = false)
    private String option;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentStatus status;

    // The reference of the payment provider, set when the payment is confirmed.
    @Column(name = "reference")
    private String reference;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Required by JPA.
    protected PaymentRecord() {
    }

    // A new payment: the option is chosen and the payment is waiting.
    public PaymentRecord(Long applicationId, String option) {
        this.applicationId = applicationId;
        this.option = option;
        this.status = PaymentStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    // The applicant picked another option before paying.
    public void changeOption(String option) {
        this.option = option;
        this.updatedAt = Instant.now();
    }

    // The provider confirmed the payment.
    public void markPaid(String reference) {
        this.status = PaymentStatus.PAID;
        this.reference = reference;
        this.paidAt = Instant.now();
        this.updatedAt = this.paidAt;
    }

    public Long getId() {
        return id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public String getOption() {
        return option;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getReference() {
        return reference;
    }

    public Instant getPaidAt() {
        return paidAt;
    }
}