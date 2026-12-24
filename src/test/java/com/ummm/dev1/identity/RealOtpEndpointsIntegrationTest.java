package com.ummm.dev1.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev3.communication.api.NotificationApi;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** The real OTP flow through the endpoints with the stub off: random code, delivery, verify. Needs PostgreSQL running. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "ummm.otp.stub-enabled=false")
class RealOtpEndpointsIntegrationTest {
    private static final String PURPOSE = "START_APPLICATION";

    @Autowired MockMvc mvc;
    @Autowired OtpApi otpApi;
    @Autowired ObjectMapper json;
    @MockBean NotificationApi notifications;

    private String email() { return "real-" + UUID.randomUUID().toString().substring(0, 8) + "@ummm.test"; }

    private void send(String email, int expectedStatus) throws Exception {
        mvc.perform(post("/api/v1/otp/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"EMAIL\",\"target\":\"" + email + "\",\"purpose\":\"" + PURPOSE + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    private ResultActions verifyCode(String email, String code) throws Exception {
        return mvc.perform(post("/api/v1/otp/verify").contentType(MediaType.APPLICATION_JSON)
                .content("{\"channel\":\"EMAIL\",\"target\":\"" + email + "\",\"purpose\":\"" + PURPOSE + "\",\"code\":\"" + code + "\"}"));
    }

    /** The code the notification module was asked to deliver. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private String deliveredCode(String email) {
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass((Class) Map.class);
        verify(notifications, atLeastOnce()).send(eq(email), eq("EMAIL"), eq("otp-verification-email.txt"), params.capture());
        return (String) params.getValue().get("otp");
    }

    @Test void sendThenVerifyWithTheDeliveredCodeReturnsAToken() throws Exception {
        String email = email();
        send(email, 204);
        String code = deliveredCode(email);
        assertTrue(code.matches("\\d{6}"));
        String body = verifyCode(email, code).andExpect(status().isOk()).andExpect(jsonPath("$.otpToken").exists())
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).get("otpToken").asText();
        var info = otpApi.validate(token, PURPOSE).orElseThrow();
        assertEquals("EMAIL", info.channel());
        assertEquals(email, info.target());
    }

    @Test void aWrongCodeIsRejected() throws Exception {
        String email = email();
        send(email, 204);
        String code = deliveredCode(email);
        verifyCode(email, "000000".equals(code) ? "111111" : "000000")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or expired OTP code"));
    }

    @Test void aCodeCannotBeUsedTwice() throws Exception {
        String email = email();
        send(email, 204);
        String code = deliveredCode(email);
        verifyCode(email, code).andExpect(status().isOk());
        verifyCode(email, code).andExpect(status().isBadRequest());
    }

    @Test void sendingTwiceQuicklyIsTooManyRequests() throws Exception {
        String email = email();
        send(email, 204);
        send(email, 429);
    }

    @Test void theStubCodeIsNotAcceptedInRealMode() throws Exception {
        String email = email();
        send(email, 204);
        assumeFalse("123456".equals(deliveredCode(email)));
        verifyCode(email, "123456").andExpect(status().isBadRequest());
    }

    @Test void aFailedDeliveryDoesNotStartTheCooldown() throws Exception {
        String email = email();
        when(notifications.send(any(), any(), any(), any())).thenThrow(new RuntimeException("smtp down")).thenReturn("msg-2");
        send(email, 503);
        send(email, 204);
    }
}