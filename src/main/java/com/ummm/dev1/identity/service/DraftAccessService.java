package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.LinkTokenApi;
import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Decides who may read or write the draft of a reference number. Same rule as the application module (ApplicationService.verifyAccess):
 * a link token for this reference number, or an otpToken whose email or phone belongs to this enquiry. Owner: Dev1.
 */
@Service
public class DraftAccessService {
    private static final String DENIED = "A valid link token or OTP token for this reference number is required";

    private final LinkTokenApi linkTokens;
    private final OtpApi otp;
    private final EnquiryApi enquiries;

    public DraftAccessService(LinkTokenApi linkTokens, OtpApi otp, EnquiryApi enquiries) {
        this.linkTokens = linkTokens;
        this.otp = otp;
        this.enquiries = enquiries;
    }

    /** Throws 401 unless the caller proves they own this reference number. Every failure gives the same message. */
    public void requireGuestAccess(String refNo, String linkToken, String otpToken) {
        boolean hasLink = hasText(linkToken);
        boolean hasOtp = hasText(otpToken);
        if (!hasLink && !hasOtp) throw denied();
        boolean allowed = hasLink ? validLink(refNo, linkToken) : validOtp(refNo, otpToken);
        if (!allowed) throw denied();
    }

    private boolean validLink(String refNo, String linkToken) {
        return linkTokens.validate(linkToken, TokenPurposes.APPLICATION_LINK)
                .filter(info -> info.refNo() != null && refNo.equals(info.refNo().trim()))
                .isPresent();
    }

    private boolean validOtp(String refNo, String otpToken) {
        Optional<OtpApi.OtpTokenInfo> info = otp.validate(otpToken, TokenPurposes.START_APPLICATION);
        if (info.isEmpty()) return false;

        EnquiryApi.ContactDto contact;
        try {
            contact = enquiries.contact(refNo);
        } catch (RuntimeException e) {
            return false; // an unknown reference number must look the same as a wrong token
        }
        if (contact == null) return false;

        String target = info.get().target();
        if ("EMAIL".equalsIgnoreCase(info.get().channel())) return sameEmail(target, contact.email());
        if ("SMS".equalsIgnoreCase(info.get().channel())) return samePhone(target, contact.phone());
        return false;
    }

    private static boolean sameEmail(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    /** Compares the last 9 digits so +94771234567 and 0771234567 are the same number. */
    private static boolean samePhone(String a, String b) {
        String x = digits(a);
        String y = digits(b);
        if (x.length() < 9 || y.length() < 9) return false;
        return x.substring(x.length() - 9).equals(y.substring(y.length() - 9));
    }

    private static String digits(String value) { return value == null ? "" : value.replaceAll("\\D", ""); }

    private static boolean hasText(String value) { return value != null && !value.isBlank(); }

    private static ResponseStatusException denied() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED, DENIED); }
}