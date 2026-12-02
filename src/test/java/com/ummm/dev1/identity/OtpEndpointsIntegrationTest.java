package com.ummm.dev1.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Public OTP endpoints, end to end. Needs PostgreSQL running, like the other integration tests. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
class OtpEndpointsIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void sendReturnsNoContentWithoutLogin() throws Exception {
        mvc.perform(post("/api/v1/otp/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"EMAIL\",\"target\":\"a@b.lk\",\"purpose\":\"START_APPLICATION\"}"))
                .andExpect(status().isNoContent());
    }

    @Test void verifyWithTheStubCodeReturnsAToken() throws Exception {
        mvc.perform(post("/api/v1/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"EMAIL\",\"target\":\"a@b.lk\",\"purpose\":\"START_APPLICATION\",\"code\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.otpToken").isNotEmpty());
    }

    @Test void verifyWithAWrongCodeIsABadRequest() throws Exception {
        mvc.perform(post("/api/v1/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"EMAIL\",\"target\":\"a@b.lk\",\"purpose\":\"START_APPLICATION\",\"code\":\"000000\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }
}