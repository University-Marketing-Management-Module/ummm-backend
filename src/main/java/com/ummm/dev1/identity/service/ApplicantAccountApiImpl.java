package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.ApplicantAccountApi;
import com.ummm.dev1.identity.entity.ApplicantAccount;
import com.ummm.dev1.identity.entity.UserAccount;
import com.ummm.dev1.identity.repository.ApplicantAccountRepository;
import com.ummm.dev1.identity.repository.UserAccountRepository;
import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.dev5.audit.api.AuditApi;
import java.security.SecureRandom;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Creates the applicant's login account after submission and emails the credentials (FR-ACC-01, 02, 03).
 * ummm.applicant-account.stub-enabled=true (local default): returns a fixed id and creates nothing.
 * Real mode (false): needs the credentials template in the communication module. A failed email keeps the account; the applicant can use
 * "forgot password". An email that belongs to a non-applicant account is never reused. The password is never logged or stored in plain text.
 * Owner: Dev1.
 */
@Service
public class ApplicantAccountApiImpl implements ApplicantAccountApi {
    private static final Logger log = LoggerFactory.getLogger(ApplicantAccountApiImpl.class);

    static final String DEFAULT_TEMPLATE = "applicant-credentials";
    private static final String APPLICANT = "APPLICANT";
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final int PASSWORD_LENGTH = 12;
    private static final SecureRandom RANDOM = new SecureRandom();

    private record Created(Long accountId, String email, String name, String temporaryPassword) {}

    private final UserAccountRepository users;
    private final ApplicantAccountRepository links;
    private final PasswordEncoder encoder;
    private final EnquiryApi enquiries;
    private final NotificationApi notifications;
    private final AuditApi audit;
    private final TransactionTemplate tx;
    private final boolean stubEnabled;
    private final String template;
    private final String loginUrl;

    @Autowired
    public ApplicantAccountApiImpl(UserAccountRepository users, ApplicantAccountRepository links, PasswordEncoder encoder,
                                   EnquiryApi enquiries, NotificationApi notifications, AuditApi audit,
                                   PlatformTransactionManager transactionManager,
                                   @Value("${ummm.applicant-account.stub-enabled:true}") boolean stubEnabled,
                                   @Value("${ummm.applicant-account.credentials-template:" + DEFAULT_TEMPLATE + "}") String template,
                                   @Value("${ummm.frontend.login-url:http://localhost:3000/login}") String loginUrl) {
        this.users = users;
        this.links = links;
        this.encoder = encoder;
        this.enquiries = enquiries;
        this.notifications = notifications;
        this.audit = audit;
        this.tx = transactionManager == null ? null : new TransactionTemplate(transactionManager);
        this.stubEnabled = stubEnabled;
        this.template = template;
        this.loginUrl = loginUrl;
    }

    /** Stub-only constructor kept for tests that build the service by hand. */
    public ApplicantAccountApiImpl() {
        this(null, null, null, null, null, null, null, true, DEFAULT_TEMPLATE, "http://localhost:3000/login");
    }

    @Override public Long createFromApplication(String refNo) {
        if (stubEnabled) return 1L;
        String ref = refNo == null ? "" : refNo.trim();
        if (ref.isEmpty()) throw new IllegalArgumentException("A reference number is required");

        Created created = tx.execute(status -> createOrLink(ref));
        if (created == null) return null;
        if (created.temporaryPassword() != null) deliverCredentials(ref, created);
        return created.accountId();
    }

    /** Database part, one transaction: find or create the account and link the reference number. */
    private Created createOrLink(String ref) {
        Optional<ApplicantAccount> existing = links.findByRefNo(ref);
        if (existing.isPresent()) return new Created(existing.get().getUserAccountId(), null, null, null);

        EnquiryApi.ContactDto contact = contactOf(ref);
        if (contact == null || contact.email() == null || contact.email().isBlank()) {
            log.warn("No email found for {}; applicant account not created", ref);
            return null;
        }
        String email = contact.email().trim().toLowerCase();

        Optional<UserAccount> sameEmail = users.findByEmailIgnoreCase(email);
        if (sameEmail.isPresent()) {
            UserAccount account = sameEmail.get();
            if (!APPLICANT.equals(account.getUserType())) {
                log.warn("The email for {} belongs to a non-applicant account; applicant account not created", ref);
                return null;
            }
            link(ref, account.getId());
            return new Created(account.getId(), null, null, null);
        }

        String name = nameOf(ref);
        String temporaryPassword = temporaryPassword();
        UserAccount account = new UserAccount();
        account.setEmail(email);
        account.setPasswordHash(encoder.encode(temporaryPassword));
        account.setFullName(name);
        account.setUserType(APPLICANT);
        account.setEnabled(true);
        account.setMustChangePassword(true);
        UserAccount saved = users.save(account);
        link(ref, saved.getId());
        audit.log(CurrentAccount.actor(), "APPLICANT_ACCOUNT_CREATED", "ACCOUNT", ref, "accountId=" + saved.getId());
        return new Created(saved.getId(), email, name, temporaryPassword);
    }

    private void link(String ref, Long accountId) {
        ApplicantAccount link = new ApplicantAccount();
        link.setRefNo(ref);
        link.setUserAccountId(accountId);
        links.save(link);
    }

    /** Sends the credentials. A failure keeps the account and never exposes the password in a log. */
    private void deliverCredentials(String ref, Created created) {
        try {
            notifications.send(created.email(), "EMAIL", template, Map.of(
                    "name", created.name(),
                    "email", created.email(),
                    "temporaryPassword", created.temporaryPassword(),
                    "loginUrl", loginUrl));
        } catch (RuntimeException e) {
            log.warn("Credentials email for {} could not be sent ({}); the applicant can use forgot password",
                    ref, e.getClass().getSimpleName());
        }
    }

    private EnquiryApi.ContactDto contactOf(String ref) {
        try {
            return enquiries.contact(ref);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String nameOf(String ref) {
        try {
            EnquiryApi.EnquiryDto enquiry = enquiries.get(ref);
            if (enquiry != null) {
                String first = enquiry.firstName() == null ? "" : enquiry.firstName().trim();
                String last = enquiry.lastName() == null ? "" : enquiry.lastName().trim();
                String full = (first + " " + last).trim();
                if (!full.isEmpty()) return full;
            }
        } catch (RuntimeException e) {
            // fall through to the generic greeting
        }
        return "Applicant";
    }

    /** 12 random characters with at least one letter and one digit, without look-alike characters (0 O 1 l I). */
    public static String temporaryPassword() {
        String all = LETTERS + DIGITS;
        char[] password = new char[PASSWORD_LENGTH];
        password[0] = LETTERS.charAt(RANDOM.nextInt(LETTERS.length()));
        password[1] = DIGITS.charAt(RANDOM.nextInt(DIGITS.length()));
        for (int i = 2; i < PASSWORD_LENGTH; i++) password[i] = all.charAt(RANDOM.nextInt(all.length()));
        for (int i = PASSWORD_LENGTH - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char swap = password[i];
            password[i] = password[j];
            password[j] = swap;
        }
        String result = new String(password);
        PasswordPolicy.check(result);
        return result;
    }
}