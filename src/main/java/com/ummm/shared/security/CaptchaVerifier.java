package com.ummm.shared.security;

/**
 * Hook for a CAPTCHA check on public forms. Interface only: no provider is chosen yet and nothing calls it. Owner: Dev1.
 * A later task adds an implementation and calls it from the enquiry and OTP endpoints.
 */
public interface CaptchaVerifier {
    boolean verify(String captchaToken, String clientIp);
}