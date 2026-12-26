package com.ummm.dev1.identity.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/**
 * The notification sender loads templates/{code}-{channel}.txt. These tests check that the files for the codes we send exist,
 * and that every placeholder in them is a parameter we actually send. No Spring context and no database needed. Owner: Dev1.
 */
class TemplateContractTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([a-zA-Z0-9_]+)}}");

    private static final Set<String> OTP_PARAMS = Set.of("otp", "purposeText", "validMinutes");
    private static final Set<String> CREDENTIAL_PARAMS = Set.of("name", "email", "temporaryPassword", "loginUrl");

    private void check(String code, String channel, Set<String> sentParams) throws IOException {
        ClassPathResource resource = new ClassPathResource("templates/" + code + "-" + channel + ".txt");
        assertTrue(resource.exists(), "Missing template file: " + resource.getPath());
        String text = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        Set<String> found = new HashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) found.add(matcher.group(1));
        assertTrue(sentParams.containsAll(found),
                resource.getPath() + " uses placeholders we do not send: " + found);
    }

    @Test void otpEmailTemplateExistsAndOnlyUsesParametersWeSend() throws IOException {
        check(OtpApiImpl.DEFAULT_EMAIL_TEMPLATE, "email", OTP_PARAMS);
    }

    @Test void otpSmsTemplateExistsAndOnlyUsesParametersWeSend() throws IOException {
        check(OtpApiImpl.DEFAULT_SMS_TEMPLATE, "sms", OTP_PARAMS);
    }

    @Test void applicantCredentialsTemplateExistsAndOnlyUsesParametersWeSend() throws IOException {
        check(ApplicantAccountApiImpl.DEFAULT_TEMPLATE, "email", CREDENTIAL_PARAMS);
    }
}