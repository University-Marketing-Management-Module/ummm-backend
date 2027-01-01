package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.api.TokenPurposes;
import com.ummm.dev1.identity.dto.ChangePasswordRequest;
import com.ummm.dev1.identity.dto.ResetPasswordRequest;
import com.ummm.dev1.identity.entity.UserAccount;
import com.ummm.dev1.identity.repository.UserAccountRepository;
import com.ummm.dev5.audit.api.AuditApi;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Password self-service (FR-ACC-04): change with OTP, forgot and reset. There is deliberately no way to change an email or phone here.
 * Until the real OTP service makes tokens single-use (Sprint 2), a verified token can be reused until it expires. Owner: Dev1.
 */
@Service
public class PasswordService {
    private static final String CHANNEL_EMAIL = "EMAIL";
    /** One message for every verification failure, so callers cannot tell which part was wrong. */
    private static final String VERIFICATION_FAILED = "Invalid or expired verification";

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final OtpApi otp;
    private final AuditApi audit;

    public PasswordService(UserAccountRepository users, PasswordEncoder encoder, OtpApi otp, AuditApi audit) {
        this.users = users;
        this.encoder = encoder;
        this.otp = otp;
        this.audit = audit;
    }

    /** A signed-in user changes their own password. Needs the current password and an otpToken for their own email. */
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        String actor = CurrentAccount.actor();
        UserAccount user = accountId(actor).flatMap(users::findById).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required"));

        if (!encoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        requireVerifiedEmail(request.otpToken(), TokenPurposes.CHANGE_PASSWORD, user.getEmail());
        PasswordPolicy.check(request.newPassword());
        if (request.newPassword().equals(request.oldPassword())) {
            throw new IllegalArgumentException("New password must be different from the current password");
        }

        user.setPasswordHash(encoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        users.save(user);
        audit.log(actor, "PASSWORD_CHANGED", "ACCOUNT", String.valueOf(user.getId()), "self-service change");
    }

    /** Sends a reset code to the email if an enabled account exists. The caller always sees the same answer. */
    @Transactional(readOnly = true)
    public void requestReset(String email) {
        users.findByEmailIgnoreCase(email.trim()).filter(UserAccount::isEnabled)
                .ifPresent(user -> otp.send(CHANNEL_EMAIL, user.getEmail(), TokenPurposes.PASSWORD_RESET));
    }

    /** Sets a new password after the email passed an OTP check with purpose PASSWORD_RESET. */
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        UserAccount user = users.findByEmailIgnoreCase(request.email().trim()).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new IllegalArgumentException(VERIFICATION_FAILED));
        requireVerifiedEmail(request.otpToken(), TokenPurposes.PASSWORD_RESET, user.getEmail());
        PasswordPolicy.check(request.newPassword());

        user.setPasswordHash(encoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        users.save(user);
        audit.log(String.valueOf(user.getId()), "PASSWORD_RESET", "ACCOUNT", String.valueOf(user.getId()), "forgot-password reset");
    }

    /** The otpToken must be valid, for this purpose, and issued for this exact email address. */
    private void requireVerifiedEmail(String otpToken, String purpose, String email) {
        Optional<OtpApi.OtpTokenInfo> info = otp.validate(otpToken, purpose);
        boolean ok = info.isPresent()
                && CHANNEL_EMAIL.equals(info.get().channel())
                && info.get().target() != null
                && info.get().target().equalsIgnoreCase(email);
        if (!ok) throw new IllegalArgumentException(VERIFICATION_FAILED);
    }

    private Optional<Long> accountId(String actor) {
        try {
            return Optional.of(Long.valueOf(actor));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}