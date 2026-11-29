
package com.ummm.dev4.application.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

// Holds the information needed to start an application.
public record ApplicationStartRequest(

        // Identifies the student's existing enquiry.
        @NotBlank(message = "Enquiry reference number is required")
        String refNo,

        // Used when the student starts through an email link.
        String linkToken,

        // Used when the student starts through OTP verification.
        String otpToken

) {

        // Requires exactly one valid access token.
        @AssertTrue(message = "Provide either a link token or an OTP token, not both.")
        public boolean isAccessTokenValid() {
                boolean hasLinkToken = linkToken != null && !linkToken.isBlank();
                boolean hasOtpToken = otpToken != null && !otpToken.isBlank();

                return hasLinkToken ^ hasOtpToken;
        }
}
