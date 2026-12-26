package com.ummm.dev4.payment.service;

import com.ummm.dev4.payment.api.PaymentApi;
import com.ummm.dev4.payment.entity.PaymentRecord;
import com.ummm.dev4.payment.repository.PaymentRecordRepository;
import com.ummm.shared.enums.PaymentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Implements the public PaymentApi that other modules call.
@Service
public class PaymentApiImpl implements PaymentApi {

    private final PaymentRecordRepository paymentRepository;

    public PaymentApiImpl(PaymentRecordRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    // NOT_PAID when the applicant has not chosen an option yet.
    @Override
    @Transactional(readOnly = true)
    public PaymentStatus status(Long applicationId) {
        return paymentRepository.findByApplicationId(applicationId)
                .map(PaymentRecord::getStatus)
                .orElse(PaymentStatus.NOT_PAID);
    }
}