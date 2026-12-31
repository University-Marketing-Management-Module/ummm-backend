package com.ummm.dev4.payment.service;

import com.ummm.dev4.payment.entity.PaymentRecord;
import com.ummm.dev4.payment.repository.PaymentRecordRepository;
import com.ummm.shared.enums.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

// Tests the status that other modules read through PaymentApi.
@ExtendWith(MockitoExtension.class)
class PaymentApiImplTest {

    @Mock private PaymentRecordRepository paymentRepository;

    @Test
    void notPaidWhenNothingWasChosen() {
        when(paymentRepository.findByApplicationId(1L)).thenReturn(Optional.empty());
        assertEquals(PaymentStatus.NOT_PAID, new PaymentApiImpl(paymentRepository).status(1L));
    }

    @Test
    void pendingAfterAnOptionWasChosen() {
        when(paymentRepository.findByApplicationId(1L)).thenReturn(Optional.of(new PaymentRecord(1L, "FULL")));
        assertEquals(PaymentStatus.PENDING, new PaymentApiImpl(paymentRepository).status(1L));
    }

    @Test
    void paidAfterTheProviderConfirmed() {
        PaymentRecord paid = new PaymentRecord(1L, "FULL");
        paid.markPaid("PAY-1");
        when(paymentRepository.findByApplicationId(1L)).thenReturn(Optional.of(paid));
        assertEquals(PaymentStatus.PAID, new PaymentApiImpl(paymentRepository).status(1L));
    }
}