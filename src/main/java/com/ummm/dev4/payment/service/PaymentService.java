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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// The payment of an application: the applicant chooses FULL or INSTALMENT, the payment provider confirms the
// result with a webhook, and the system records it (FR-PAY-05, FR-PAY-07). The system does not take the
// payment itself (SRS out of scope).
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRecordRepository paymentRepository;
    private final ApplicationApi applicationApi;
    private final AuditApi auditApi;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectProvider<RegistrationApi> registrationApiProvider;
    private final String webhookSecret;

    public PaymentService(PaymentRecordRepository paymentRepository,
                          ApplicationApi applicationApi,
                          AuditApi auditApi,
                          ApplicationEventPublisher eventPublisher,
                          ObjectProvider<RegistrationApi> registrationApiProvider,
                          @Value("${ummm.payment.webhook-secret:}") String webhookSecret) {
        this.paymentRepository = paymentRepository;
        this.applicationApi = applicationApi;
        this.auditApi = auditApi;
        this.eventPublisher = eventPublisher;
        this.registrationApiProvider = registrationApiProvider;
        this.webhookSecret = webhookSecret;
    }

    // Reads the payment. Staff need no token; everyone else needs a link or OTP token of this application.
    @Transactional(readOnly = true)
    public PaymentResponse get(Long applicationId, String linkToken, String otpToken, boolean staff) {
        if (!staff) {
            applicationApi.requireAccess(applicationId, linkToken, otpToken);
        }
        ApplicationDto application = applicationApi.get(applicationId); // 404 if it does not exist
        return toResponse(application, paymentRepository.findByApplicationId(applicationId).orElse(null));
    }

    // The applicant chooses FULL or INSTALMENT. The status becomes PENDING. The option can be changed until paid.
    @Transactional
    public PaymentResponse chooseOption(Long applicationId, String option, String linkToken, String otpToken) {
        applicationApi.requireAccess(applicationId, linkToken, otpToken);
        ApplicationDto application = applicationApi.get(applicationId);

        // TODO(DEV03): also require that an offer was issued, once OfferIssued can be checked through an api.
        if ("DRAFT".equals(application.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Submit the application before choosing a payment option.");
        }

        PaymentRecord payment = paymentRepository.findByApplicationId(applicationId).orElse(null);
        if (payment == null) {
            payment = new PaymentRecord(applicationId, option);
        } else if (payment.getStatus() == PaymentStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The payment is already complete.");
        } else {
            payment.changeOption(option);
        }
        payment = paymentRepository.save(payment);

        auditApi.log("APPLICANT", "PAYMENT_OPTION_CHOSEN", "APPLICATION", application.refNo(), "Option " + option);
        return toResponse(application, payment);
    }

    // The result of a payment, sent by the payment provider. The secret proves it is the provider.
    // A repeated PAID message changes nothing and does not publish the event again.
    public PaymentResponse handleWebhook(String secret, PaymentWebhookRequest request) {
        if (!secretMatches(secret)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook secret.");
        }
        ApplicationDto application = applicationApi.get(request.applicationId());
        PaymentRecord payment = paymentRepository.findByApplicationId(request.applicationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No payment was started for this application."));

        if (payment.getStatus() == PaymentStatus.PAID) {
            return toResponse(application, payment);
        }
        if ("FAILED".equals(request.result())) {
            auditApi.log("PAYMENT_PROVIDER", "PAYMENT_FAILED", "APPLICATION", application.refNo(),
                    "Reference " + request.reference());
            return toResponse(application, payment); // stays PENDING so the applicant can try again
        }

        payment.markPaid(request.reference());
        payment = paymentRepository.save(payment);
        auditApi.log("PAYMENT_PROVIDER", "PAYMENT_PAID", "APPLICATION", application.refNo(),
                "Reference " + request.reference());

        eventPublisher.publishEvent(new Events.PaymentPaid(application.id(), application.refNo()));
        startRegistration(application);
        return toResponse(application, payment);
    }

    // Asks DEV05 to start the registration and IIT ID process. A problem there must not undo the payment.
    private void startRegistration(ApplicationDto application) {
        RegistrationApi registrationApi = registrationApiProvider.getIfAvailable();
        if (registrationApi == null) {
            return;
        }
        try {
            registrationApi.start(application.id());
        } catch (RuntimeException e) {
            log.warn("Registration could not be started for {}: {}", application.refNo(), e.getMessage());
        }
    }

    // Compares in constant time. An empty secret in the settings means the webhook is switched off.
    private boolean secretMatches(String given) {
        if (webhookSecret == null || webhookSecret.isBlank() || given == null) {
            return false;
        }
        return MessageDigest.isEqual(webhookSecret.getBytes(StandardCharsets.UTF_8),
                given.getBytes(StandardCharsets.UTF_8));
    }

    private static PaymentResponse toResponse(ApplicationDto application, PaymentRecord payment) {
        if (payment == null) {
            return new PaymentResponse(application.id(), application.refNo(), null, PaymentStatus.NOT_PAID, null, null);
        }
        return new PaymentResponse(application.id(), application.refNo(), payment.getOption(),
                payment.getStatus(), payment.getReference(), payment.getPaidAt());
    }
}