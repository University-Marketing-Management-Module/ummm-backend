package com.ummm.dev4.application.dto;

import jakarta.validation.constraints.AssertTrue;

// Holds the applicant's confirmations when submitting an application.
public record ApplicationSubmitRequest(

        // Used when the applicant arrived through an email link.
        String linkToken,

        // Used when the applicant arrived through OTP verification.
        String otpToken,

        @AssertTrue(message = "Confirm that the entered details are correct.")
        boolean detailsConfirmed,

        @AssertTrue(message = "Accept the privacy notice to submit.")
        boolean privacyNoticeAccepted,

        // Required for applicants under 18.
        boolean guardianConsent

) {

    // Requires exactly one valid access token.
    @AssertTrue(message = "Provide either a link token or an OTP token, not both.")
    public boolean isAccessTokenValid() {
        boolean hasLinkToken = linkToken != null && !linkToken.isBlank();
        boolean hasOtpToken = otpToken != null && !otpToken.isBlank();

        return hasLinkToken ^ hasOtpToken;
    }
}