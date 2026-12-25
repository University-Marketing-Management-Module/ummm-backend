package com.ummm.dev4.payment.controller;

import com.ummm.dev4.payment.dto.PaymentOptionRequest;
import com.ummm.dev4.payment.dto.PaymentResponse;
import com.ummm.dev4.payment.dto.PaymentWebhookRequest;
import com.ummm.dev4.payment.service.PaymentService;
import com.ummm.shared.permissions.Permissions;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

// Payment status, the payment option and the provider webhook.
@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Payment status and option (applicant with a token, or staff).
    @GetMapping("/applications/{id}/payment")
    public PaymentResponse get(
            @PathVariable Long id,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken,
            Authentication authentication) {
        return paymentService.get(id, linkToken, otpToken, isStaff(authentication));
    }

    // The applicant chooses FULL or INSTALMENT.
    @PostMapping("/applications/{id}/payment/option")
    public PaymentResponse chooseOption(
            @PathVariable Long id,
            @Valid @RequestBody PaymentOptionRequest request,
            @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
            @RequestHeader(value = "X-Otp-Token", required = false) String otpToken) {
        return paymentService.chooseOption(id, request.option(), linkToken, otpToken);
    }

    // Result from the payment provider. Public URL (no JWT); the secret in the header proves who sent it.
    @PostMapping("/payments/webhook")
    public PaymentResponse webhook(
            @RequestHeader(value = "X-Webhook-Secret", required = false) String secret,
            @Valid @RequestBody PaymentWebhookRequest request) {
        return paymentService.handleWebhook(secret, request);
    }

    // Staff who may see payments: APPLICATION_REVIEW (JWT PERM_...).
    private static boolean isStaff(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> ("PERM_" + Permissions.APPLICATION_REVIEW).equals(a.getAuthority()));
    }
}