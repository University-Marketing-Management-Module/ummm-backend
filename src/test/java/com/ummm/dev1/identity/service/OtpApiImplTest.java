package com.ummm.dev1.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ummm.dev3.communication.api.NotificationApi;
import com.ummm.shared.security.JwtService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

/** Real and stub OTP modes with every collaborator mocked. No Spring context and no database needed. Owner: Dev1. */
class OtpApiImplTest {
    private static final String EMAIL = "a@b.lk";
    private static final String PURPOSE = "START_APPLICATION";
    private static final OtpCodeService.IssuedCode ISSUED = new OtpCodeService.IssuedCode(7L, "482913", 10);

    private final JwtService jwt = mock(JwtService.class);
    private final OtpCodeService codes = mock(OtpCodeService.class);
    private final NotificationApi notifications = mock(NotificationApi.class);

    private OtpApiImpl real() {
        return new OtpApiImpl(jwt, codes, notifications, false, "123456", 30, "otp-verification-email.txt", "otp-verification-sms.txt");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private ArgumentCaptor<Map<String, Object>> paramsCaptor() { return ArgumentCaptor.forClass((Class) Map.class); }

    @Test void stubModeAcceptsTheFixedCodeAndReturnsAToken() {
        when(jwt.createOtpToken("EMAIL", EMAIL, PURPOSE, 30)).thenReturn("signed-token");
        OtpApiImpl stub = new OtpApiImpl(jwt, true, "123456", 30);
        assertEquals("signed-token", stub.verify("EMAIL", EMAIL, PURPOSE, "123456"));
        assertThrows(IllegalArgumentException.class, () -> stub.verify("EMAIL", EMAIL, PURPOSE, "000000"));
    }

    @Test void stubModeNeverIssuesOrDeliversACode() {
        new OtpApiImpl(jwt, codes, notifications, true, "123456", 30, "e.txt", "s.txt").send("EMAIL", EMAIL, PURPOSE);
        verifyNoInteractions(codes, notifications);
    }

    @Test void realSendDeliversTheCodeThroughTheEmailTemplate() {
        when(codes.issue("EMAIL", EMAIL, PURPOSE)).thenReturn(ISSUED);
        real().send("email", " " + EMAIL + " ", PURPOSE);
        ArgumentCaptor<Map<String, Object>> params = paramsCaptor();
        verify(notifications).send(eq(EMAIL), eq("EMAIL"), eq("otp-verification-email.txt"), params.capture());
        assertEquals("482913", params.getValue().get("otp"));
        assertEquals("start your application", params.getValue().get("purposeText"));
        assertEquals(10, params.getValue().get("validMinutes"));
    }

    @Test void realSendUsesTheSmsTemplateForSms() {
        when(codes.issue("SMS", "0771234567", "PASSWORD_RESET")).thenReturn(ISSUED);
        real().send("SMS", "0771234567", "PASSWORD_RESET");
        ArgumentCaptor<Map<String, Object>> params = paramsCaptor();
        verify(notifications).send(eq("0771234567"), eq("SMS"), eq("otp-verification-sms.txt"), params.capture());
        assertEquals("reset your password", params.getValue().get("purposeText"));
    }

    @Test void aFailedDeliveryCancelsTheCodeAndReports503() {
        when(codes.issue("EMAIL", EMAIL, PURPOSE)).thenReturn(ISSUED);
        doThrow(new RuntimeException("smtp down")).when(notifications).send(any(), any(), any(), any());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> real().send("EMAIL", EMAIL, PURPOSE));
        assertEquals(503, ex.getStatusCode().value());
        assertFalse(String.valueOf(ex.getReason()).contains("482913"));
        verify(codes).cancel(7L);
    }

    @Test void realVerifyChecksTheCodeThenSignsAToken() {
        when(jwt.createOtpToken("EMAIL", EMAIL, PURPOSE, 30)).thenReturn("signed-token");
        assertEquals("signed-token", real().verify("EMAIL", EMAIL, PURPOSE, "482913"));
        verify(codes).verify("EMAIL", EMAIL, PURPOSE, "482913");
    }

    @Test void aWrongCodeNeverGetsAToken() {
        doThrow(new IllegalArgumentException("Invalid or expired OTP code")).when(codes).verify(any(), any(), any(), any());
        assertThrows(IllegalArgumentException.class, () -> real().verify("EMAIL", EMAIL, PURPOSE, "000000"));
        verify(jwt, never()).createOtpToken(any(), any(), any(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test void anUnknownChannelIsRejectedBeforeAnythingIsSent() {
        assertThrows(IllegalArgumentException.class, () -> real().send("FAX", EMAIL, PURPOSE));
        verifyNoInteractions(codes, notifications);
    }
}