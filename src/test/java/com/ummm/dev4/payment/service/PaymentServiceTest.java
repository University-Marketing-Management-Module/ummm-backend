package com.ummm.dev4.payment.service;

import com.ummm.dev4.application.api.ApplicationApi;
import com.ummm.dev4.application.api.ApplicationApi.ApplicationDto;
import com.ummm.dev4.payment.dto.PaymentResponse;
import com.ummm.dev4.payment.dto.PaymentWebhookRequest;
import com.ummm.dev4.payment.entity.PaymentRecord;
import com.ummm.dev4.payment.repository.PaymentRecordRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.registration.api.RegistrationApi;
import com.ummm.shared.enums.PaymentStatus;
import com.ummm.shared.events.Events;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Tests the payment option, the payment status and the provider webhook.
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String SECRET = "test-secret";

    @Mock private PaymentRecordRepository paymentRepository;
    @Mock private ApplicationApi applicationApi;
    @Mock private AuditApi auditApi;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private ObjectProvider<RegistrationApi> registrationApiProvider;
    @Mock private RegistrationApi registrationApi;

    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(paymentRepository, applicationApi, auditApi, eventPublisher,
                registrationApiProvider, SECRET);
    }

    private static ApplicationDto application(String status) {
        return new ApplicationDto(7L, "ENQ-1", status, "NOT_STARTED");
    }

    private static PaymentWebhookRequest webhook(String result) {
        return new PaymentWebhookRequest(7L, "PAY-123", result);
    }

    // ---------------------------------------------------------------- read

    @Test
    void noRowMeansNotPaid() {
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.empty());

        PaymentResponse response = service.get(7L, "l", null, false);

        assertEquals(PaymentStatus.NOT_PAID, response.status());
        assertNull(response.option());
        verify(applicationApi).requireAccess(7L, "l", null);
    }

    @Test
    void staffNeedNoToken() {
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(new PaymentRecord(7L, "FULL")));

        PaymentResponse response = service.get(7L, null, null, true);

        assertEquals(PaymentStatus.PENDING, response.status());
        assertEquals("FULL", response.option());
        verify(applicationApi, never()).requireAccess(any(), any(), any());
    }

    // ---------------------------------------------------------------- option

    @Test
    void choosingAnOptionCreatesAPendingPaymentAndIsAudited() {
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(i -> i.getArgument(0));

        PaymentResponse response = service.chooseOption(7L, "INSTALMENT", null, "otp");

        assertEquals(PaymentStatus.PENDING, response.status());
        assertEquals("INSTALMENT", response.option());
        verify(auditApi).log(eq("APPLICANT"), eq("PAYMENT_OPTION_CHOSEN"), eq("APPLICATION"), eq("ENQ-1"), anyString());
    }

    @Test
    void theOptionCanBeChangedBeforePaying() {
        PaymentRecord existing = new PaymentRecord(7L, "FULL");
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(existing));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(i -> i.getArgument(0));

        PaymentResponse response = service.chooseOption(7L, "INSTALMENT", "l", null);

        assertEquals("INSTALMENT", response.option());
        assertEquals(PaymentStatus.PENDING, response.status());
    }

    @Test
    void aDraftApplicationCannotChooseAnOption() {
        when(applicationApi.get(7L)).thenReturn(application("DRAFT"));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.chooseOption(7L, "FULL", "l", null));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void aPaidPaymentCannotBeChanged() {
        PaymentRecord paid = new PaymentRecord(7L, "FULL");
        paid.markPaid("PAY-1");
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(paid));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.chooseOption(7L, "INSTALMENT", "l", null));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertEquals("FULL", paid.getOption());
    }

    // ---------------------------------------------------------------- webhook

    @Test
    void aWrongSecretIsRefusedAndNothingHappens() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.handleWebhook("wrong", webhook("PAID")));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
        verifyNoInteractions(paymentRepository, eventPublisher);
    }

    @Test
    void aMissingSecretIsRefused() {
        assertThrows(ResponseStatusException.class, () -> service.handleWebhook(null, webhook("PAID")));
    }

    @Test
    void anEmptySecretInTheSettingsSwitchesTheWebhookOff() {
        PaymentService off = new PaymentService(paymentRepository, applicationApi, auditApi, eventPublisher,
                registrationApiProvider, "");

        assertThrows(ResponseStatusException.class, () -> off.handleWebhook("", webhook("PAID")));
    }

    @Test
    void aPaidResultMarksPaidPublishesTheEventAndStartsRegistration() {
        PaymentRecord pending = new PaymentRecord(7L, "FULL");
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(i -> i.getArgument(0));
        when(registrationApiProvider.getIfAvailable()).thenReturn(registrationApi);

        PaymentResponse response = service.handleWebhook(SECRET, webhook("PAID"));

        assertEquals(PaymentStatus.PAID, response.status());
        assertEquals("PAY-123", response.reference());
        assertNotNull(response.paidAt());
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(new Events.PaymentPaid(7L, "ENQ-1"), event.getValue());
        verify(registrationApi).start(7L);
        verify(auditApi).log(eq("PAYMENT_PROVIDER"), eq("PAYMENT_PAID"), eq("APPLICATION"), eq("ENQ-1"), anyString());
    }

    @Test
    void aRepeatedPaidResultDoesNothingAgain() {
        PaymentRecord paid = new PaymentRecord(7L, "FULL");
        paid.markPaid("PAY-123");
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(paid));

        PaymentResponse response = service.handleWebhook(SECRET, webhook("PAID"));

        assertEquals(PaymentStatus.PAID, response.status());
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(eventPublisher, registrationApi);
    }

    @Test
    void aFailedResultKeepsThePaymentPending() {
        PaymentRecord pending = new PaymentRecord(7L, "FULL");
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(pending));

        PaymentResponse response = service.handleWebhook(SECRET, webhook("FAILED"));

        assertEquals(PaymentStatus.PENDING, response.status());
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
        verify(auditApi).log(eq("PAYMENT_PROVIDER"), eq("PAYMENT_FAILED"), eq("APPLICATION"), eq("ENQ-1"), anyString());
    }

    @Test
    void aResultForAnApplicationWithoutAPaymentIsNotFound() {
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.handleWebhook(SECRET, webhook("PAID")));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void aProblemStartingRegistrationDoesNotUndoThePayment() {
        PaymentRecord pending = new PaymentRecord(7L, "FULL");
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(i -> i.getArgument(0));
        when(registrationApiProvider.getIfAvailable()).thenReturn(registrationApi);
        doThrow(new IllegalStateException("IIT down")).when(registrationApi).start(7L);

        PaymentResponse response = service.handleWebhook(SECRET, webhook("PAID"));

        assertEquals(PaymentStatus.PAID, response.status());
    }

    @Test
    void paidWorksWhenDev5HasNoRegistrationYet() {
        PaymentRecord pending = new PaymentRecord(7L, "FULL");
        when(applicationApi.get(7L)).thenReturn(application("SUBMITTED"));
        when(paymentRepository.findByApplicationId(7L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(i -> i.getArgument(0));
        when(registrationApiProvider.getIfAvailable()).thenReturn(null);

        assertEquals(PaymentStatus.PAID, service.handleWebhook(SECRET, webhook("PAID")).status());
    }
}